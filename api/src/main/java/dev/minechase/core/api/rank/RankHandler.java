package dev.minechase.core.api.rank;

import com.google.gson.reflect.TypeToken;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.backend.BackedCache;
import dev.minechase.core.api.backend.RankBackend;
import dev.minechase.core.api.grant.packet.GrantUpdatePacket;
import dev.minechase.core.api.permission.PermissionHandler;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.rank.packet.RankDeletePacket;
import dev.minechase.core.api.rank.packet.RankUpdatePacket;
import lombok.Getter;
import org.bson.Document;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class RankHandler implements IModule {

    public static final TypeToken<List<ScopedPermission>> SCOPED_PERMISSIONS = new TypeToken<>() {};

    private final Map<UUID, Rank> ranks;
    /**
     * Null when this server reads and writes ranks in Mongo itself.
     */
    private final BackedCache<Rank> backend;
    private MongoCollection<Document> collection;
    /**
     * Stands in while the backend has no default rank. Kept so players given it can still look it up by id.
     */
    private volatile Rank temporaryDefaultRank;

    public RankHandler() {
        this(null);
    }

    public RankHandler(RankBackend backend) {
        this.ranks = new ConcurrentHashMap<>();
        this.backend = backend == null ? null : new BackedCache<>("ranks", backend, this.ranks, Rank::getId, rank -> new Rank(rank.toDocument()));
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
            // Throws if the backend can't be reached: running with no ranks would strip everyone's permissions.
            this.backend.load();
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
            return this.getTemporaryDefaultRank();
        }

        if (defaultRank == null) {
            defaultRank = new Rank("Default");
            defaultRank.setDefaultRank(true);

            new RankUpdatePacket(defaultRank).send();
            this.saveRank(defaultRank);
        }

        return defaultRank;
    }

    private synchronized Rank getTemporaryDefaultRank() {
        // The backend creates the default rank when it starts; don't race it from every server.
        if (this.temporaryDefaultRank == null) {
            CoreAPI.getInstance().warning("The backend API returned no default rank. Using a temporary one until it does.");

            Rank temporary = new Rank("Default");
            temporary.setDefaultRank(true);
            this.temporaryDefaultRank = temporary;
        }

        return this.temporaryDefaultRank;
    }

    public Rank getRank(String name) {
        return this.ranks.values().stream().filter(rank -> rank.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Rank getRankById(UUID id) {
        Rank rank = this.ranks.get(id);

        if (rank == null && this.temporaryDefaultRank != null && this.temporaryDefaultRank.getId().equals(id)) {
            // Once a real default rank exists, players given the temporary one move to it.
            return this.getDefaultRank();
        }

        return rank;
    }

    public void removeRank(Rank rank) {
        if (this.isRemote()) {
            this.backend.receiveDelete(rank.getId());
            return;
        }

        this.ranks.remove(rank.getId());
    }

    /**
     * Handles a rank changed by any server, then refreshes this server's online players who have it.
     */
    public void updateRank(Rank rank) {
        if (this.isRemote()) {
            this.backend.receiveUpdate(rank);
        } else {
            this.ranks.put(rank.getId(), rank);
        }

        PermissionHandler permissionHandler = CoreAPI.getInstance().getPermissionHandler();

        // Null if the packet arrives while this server is still starting.
        if (permissionHandler != null) permissionHandler.onRankUpdate(rank.getId());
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
     * couldn't be reached, and this server goes back to the last saved copy of the rank.
     */
    public CompletableFuture<Void> pushUpdate(Rank rank) {
        if (!this.isRemote()) {
            new RankUpdatePacket(rank).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.save(rank);
    }

    /**
     * Deletes a rank everywhere. Same rules as {@link #pushUpdate(Rank)}.
     */
    public CompletableFuture<Void> pushDelete(Rank rank) {
        if (!this.isRemote()) {
            new RankDeletePacket(rank).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.delete(rank);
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
