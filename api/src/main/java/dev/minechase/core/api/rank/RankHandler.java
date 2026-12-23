package dev.minechase.core.api.rank;

import com.google.gson.reflect.TypeToken;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.backend.DocumentHandler;
import dev.minechase.core.api.backend.DocumentStore;
import dev.minechase.core.api.backend.MongoDocumentStore;
import dev.minechase.core.api.grant.packet.GrantUpdatePacket;
import dev.minechase.core.api.permission.PermissionHandler;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.rank.packet.RankDeletePacket;
import dev.minechase.core.api.rank.packet.RankUpdatePacket;
import lombok.Getter;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Getter
public class RankHandler extends DocumentHandler<Rank> {

    public static final TypeToken<List<ScopedPermission>> SCOPED_PERMISSIONS = new TypeToken<>() {};

    /**
     * Stands in while the store has no default rank. Kept so players given it can still look it up by id.
     */
    private volatile Rank temporaryDefaultRank;

    public RankHandler() {
        this(new MongoDocumentStore<>("Ranks", Rank::new, RankUpdatePacket::new, RankDeletePacket::new));
    }

    public RankHandler(DocumentStore<Rank> store) {
        super("ranks", store, Rank::new);
    }

    @Override
    public void load() {
        super.load();
        this.getDefaultRank();
    }

    public Map<UUID, Rank> getRanks() {
        return this.getValues();
    }

    public Rank getDefaultRank() {
        Rank defaultRank = this.getSortedRanks().stream().filter(Rank::isDefaultRank).findFirst().orElse(null);

        if (defaultRank != null) return defaultRank;

        return this.getStore().ownsData() ? this.createDefaultRank() : this.getTemporaryDefaultRank();
    }

    private synchronized Rank createDefaultRank() {
        // Another thread may have created it first.
        Rank existing = this.getSortedRanks().stream().filter(Rank::isDefaultRank).findFirst().orElse(null);

        if (existing != null) return existing;

        Rank defaultRank = new Rank("Default");
        defaultRank.setDefaultRank(true);

        this.pushUpdate(defaultRank).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't save the default rank: " + throwable);
            return null;
        });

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
        return this.findByName(name);
    }

    public Rank getRankById(UUID id) {
        Rank rank = this.getRanks().get(id);

        if (rank == null && this.temporaryDefaultRank != null && this.temporaryDefaultRank.getId().equals(id)) {
            // Once a real default rank exists, players given the temporary one move to it.
            return this.getDefaultRank();
        }

        return rank;
    }

    @Override
    public CompletableFuture<Void> pushDelete(Rank rank) {
        return super.pushDelete(rank).thenRun(() -> {
            if (this.getStore().ownsData()) this.removeGrantsOf(rank);
        });
    }

    /**
     * Refreshes this server's online players who have the changed rank.
     */
    @Override
    protected void onUpdated(UUID id) {
        PermissionHandler permissionHandler = CoreAPI.getInstance().getPermissionHandler();

        // Null if the packet arrives while this server is still starting.
        if (permissionHandler != null) permissionHandler.onRankUpdate(id);
    }

    /**
     * Marks removed every grant of a deleted rank. Run by the server that deleted the rank from Mongo.
     * Only looks at that rank: a rank this server just doesn't know about yet must keep its grants.
     */
    private void removeGrantsOf(Rank rank) {
        CoreAPI.getInstance().getGrantHandler().fetchAllGrants().whenCompleteAsync((grants, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                return;
            }

            grants.forEach(grant -> {
                if (!rank.getId().equals(grant.getRankId())) return;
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
        return this.getRanks().values().stream().sorted(Comparator.comparingInt(Rank::getWeight)).toList();
    }

}
