package dev.minechase.core.api.rank;

import com.google.gson.reflect.TypeToken;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.backend.RankBackend;
import dev.minechase.core.api.grant.packet.GrantUpdatePacket;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.rank.packet.RankDeletePacket;
import dev.minechase.core.api.rank.packet.RankUpdatePacket;
import lombok.Getter;
import org.bson.Document;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Getter
public class RankHandler implements IModule {

    public static final TypeToken<List<ScopedPermission>> SCOPED_PERMISSIONS = new TypeToken<>() {};

    /**
     * How long startup waits for the backend to return the ranks.
     */
    private static final long BACKEND_LOAD_TIMEOUT_SECONDS = 15;

    private final Map<UUID, Rank> ranks;
    /**
     * Null when this server reads and writes ranks in Mongo itself.
     */
    private final RankBackend backend;
    private MongoCollection<Document> collection;
    private boolean warnedMissingDefault;

    public RankHandler() {
        this(null);
    }

    public RankHandler(RankBackend backend) {
        this.ranks = new ConcurrentHashMap<>();
        this.backend = backend;
    }

    /**
     * @return true if ranks go through the backend API instead of Mongo
     */
    public boolean isRemote() {
        return this.backend != null;
    }

    @Override
    public void load() {
        if (this.isRemote()) {
            List<Rank> loaded;

            try {
                loaded = this.backend.fetchAll().get(BACKEND_LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (Exception e) {
                // Running with no ranks would strip everyone's permissions, so refuse to start instead.
                throw new IllegalStateException("Couldn't load ranks from the backend API", e);
            }

            loaded.forEach(rank -> this.ranks.put(rank.getId(), rank));
            CoreAPI.getInstance().info("Loaded " + loaded.size() + " ranks from the backend API.");
            this.getDefaultRank();
            return;
        }

        this.collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Ranks");

        for (Document document : this.collection.find()) {
            Rank rank = new Rank(document);

            this.ranks.put(rank.getId(), rank);
        }

        this.getDefaultRank();
    }

    @Override
    public void unload() {

    }

    public Rank getDefaultRank() {
        Rank defaultRank = this.getSortedRanks().stream().filter(Rank::isDefaultRank).findFirst().orElse(null);

        if (defaultRank == null && this.isRemote()) {
            // The backend creates the default rank when it starts; don't race it from every server.
            if (!this.warnedMissingDefault) {
                CoreAPI.getInstance().warning("The backend API returned no default rank. Using a temporary one until it does.");
                this.warnedMissingDefault = true;
            }

            Rank temporary = new Rank("Default");
            temporary.setDefaultRank(true);
            return temporary;
        }

        if (defaultRank == null) {
            defaultRank = new Rank("Default");
            defaultRank.setDefaultRank(true);

            new RankUpdatePacket(defaultRank).send();
            this.saveRank(defaultRank);
        }

        return defaultRank;
    }

    public Rank getRank(String name) {
        return this.ranks.values().stream().filter(rank -> rank.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Rank getRankById(UUID id) {
        return this.ranks.getOrDefault(id, null);
    }

    public void removeRank(Rank rank) {
        this.ranks.remove(rank.getId());
    }

    public void updateRank(Rank rank) {
        this.ranks.put(rank.getId(), rank);
    }

    /**
     * Deletes the rank from Mongo. Only for servers that own Mongo (the backend, or a server not using the backend).
     */
    public void deleteRank(Rank rank) {
        this.requireMongo();
        this.collection.deleteOne(Filters.eq("id", rank.getId().toString()));
    }

    /**
     * Saves the rank to Mongo. Only for servers that own Mongo (the backend, or a server not using the backend).
     */
    public void saveRank(Rank rank) {
        this.requireMongo();
        this.collection.replaceOne(Filters.eq("id", rank.getId().toString()), rank.toDocument(), new ReplaceOptions().upsert(true));
    }

    /**
     * Saves a changed rank and tells every server about it.
     * <p>
     * Without a backend this sends {@link RankUpdatePacket} as before (this server saves it) and completes right away.
     * With a backend, the backend saves it and publishes the packet; the future fails if the backend refused or
     * couldn't be reached, and the rank is reloaded from the backend so this server doesn't keep the unsaved edit.
     */
    public CompletableFuture<Void> pushUpdate(Rank rank) {
        if (!this.isRemote()) {
            new RankUpdatePacket(rank).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.save(rank)
                .thenRun(() -> this.updateRank(rank))
                .whenComplete((ignored, throwable) -> {
                    if (throwable != null) this.refreshRank(rank.getId());
                });
    }

    /**
     * Deletes a rank everywhere. Same rules as {@link #pushUpdate(Rank)}.
     */
    public CompletableFuture<Void> pushDelete(Rank rank) {
        if (!this.isRemote()) {
            new RankDeletePacket(rank).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.delete(rank.getId()).thenRun(() -> this.removeRank(rank));
    }

    /**
     * Replaces the cached copy of a rank with the backend's copy. Does nothing without a backend.
     */
    public CompletableFuture<Void> refreshRank(UUID id) {
        if (!this.isRemote()) return CompletableFuture.completedFuture(null);

        return this.backend.fetch(id).thenAccept(rank -> {
            if (rank == null) {
                this.ranks.remove(id);
                return;
            }

            this.updateRank(rank);
        }).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't reload rank " + id + " from the backend API: " + throwable.getMessage());
            return null;
        });
    }

    /**
     * Marks removed every grant whose rank no longer exists. Run by the server that deleted the rank.
     */
    public void removeGrantsOfDeletedRanks() {
        CoreAPI.getInstance().getGrantHandler().fetchAllGrants().whenCompleteAsync((grants, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                return;
            }

            grants.forEach(grant -> {
                if (grant.getRank() != null) return;
                if (grant.isRemoved()) return;

                grant.setRemovedAt(System.currentTimeMillis());
                grant.setRemovedReason("Rank Deleted");
                grant.setRemovedBy(null);
                grant.setRemovedOn(CoreAPI.getInstance().getServerName());

                new GrantUpdatePacket(grant).send();
            });
        });
    }

    public List<Rank> getSortedRanks() {
        return this.ranks.values().stream().sorted(Comparator.comparingInt(Rank::getWeight)).toList();
    }

    private void requireMongo() {
        if (this.isRemote()) {
            throw new IllegalStateException("This server uses the backend API for ranks; use pushUpdate/pushDelete instead.");
        }
    }

}
