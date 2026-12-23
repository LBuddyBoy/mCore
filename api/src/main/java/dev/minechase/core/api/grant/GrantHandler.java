package dev.minechase.core.api.grant;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.GrantStore;
import dev.minechase.core.api.backend.MongoGrantStore;
import dev.minechase.core.api.backend.PlayerDocumentHandler;
import dev.minechase.core.api.grant.comparator.GrantComparator;
import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.user.model.User;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class GrantHandler extends PlayerDocumentHandler<Grant, GrantStore> {

    public GrantHandler() {
        this(new MongoGrantStore());
    }

    public GrantHandler(GrantStore store) {
        super("grants", store, Grant::new);
    }

    public CompletableFuture<List<Grant>> getGrants(UUID targetUUID) {
        return this.find(targetUUID);
    }

    public CompletableFuture<List<Grant>> getSortedGrants(UUID targetUUID) {
        return this.getGrants(targetUUID).thenApplyAsync(grants -> grants.stream().sorted(new GrantComparator()).toList());
    }

    public CompletableFuture<List<Grant>> getValidGrants(UUID targetUUID) {
        return this.getGrants(targetUUID).thenApplyAsync(grants -> grants.stream().filter(
                grant -> grant.isValidLocal() && !grant.isRemoved() && !grant.isExpired() && grant.getRank() != null
        ).sorted(Comparator.comparingInt(Grant::getWeight)).toList());
    }

    /**
     * Removes every player's grants of a rank, one at a time.
     */
    public CompletableFuture<Void> removeGrantsOf(UUID rankId, String reason) {
        return this.getStore().fetchByRank(rankId).thenCompose(grants -> {
            CompletableFuture<Void> last = CompletableFuture.completedFuture(null);

            for (Grant grant : grants) {
                last = last.thenCompose(ignored -> this.pushRemove(grant, null, reason)).handle((ignored, throwable) -> {
                    if (throwable != null) {
                        CoreAPI.getInstance().warning("Couldn't remove grant " + grant.getId() + " of " + grant.getTargetUUID() + " (" + reason + "): " + throwable);
                    }

                    return null;
                });
            }

            return last;
        });
    }

    @Override
    protected void onUpdated(UUID playerUUID) {
        this.updateActiveGrant(playerUUID);
    }

    public void updateActiveGrant(UUID playerUUID) {
        User user = CoreAPI.getInstance().getUserHandler().getUser(playerUUID);

        if (user == null) return;

        user.updateActiveGrant();
    }

    /**
     * Called when the rank shown on this server changes, including right after the user is loaded.
     */
    public void onRankChange(User user, Grant previousGrant, Grant newGrant) {

    }

    /**
     * Called on every server when a grant is removed or runs out.
     */
    public void onGrantRemoved(Grant grant) {

    }

}
