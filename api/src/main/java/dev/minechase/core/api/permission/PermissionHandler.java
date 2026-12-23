package dev.minechase.core.api.permission;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.backend.player.MongoPlayerDocumentStore;
import dev.minechase.core.api.backend.player.PlayerDocumentHandler;
import dev.minechase.core.api.backend.player.PlayerDocumentStore;
import dev.minechase.core.api.permission.packet.PermissionUpdatePacket;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PermissionHandler extends PlayerDocumentHandler<ScopedPermission, PlayerDocumentStore<ScopedPermission>> {

    public PermissionHandler() {
        this(new MongoPlayerDocumentStore<>("Permissions", ScopedPermission::new, permission -> List.of(new PermissionUpdatePacket(permission))));
    }

    public PermissionHandler(PlayerDocumentStore<ScopedPermission> store) {
        super("permissions", store, ScopedPermission::new);
    }

    /**
     * @return the player's own permissions by node, without those of their ranks. If a node was given more than once,
     * only the newest counts, even if it has been removed.
     */
    public CompletableFuture<Map<String, ScopedPermission>> getPermissions(UUID playerUUID) {
        return this.find(playerUUID).thenApply(permissions -> {
            Map<String, ScopedPermission> byNode = new HashMap<>();

            permissions.stream().sorted(Comparator.comparingLong(ScopedPermission::getSentAt))
                    .forEach(permission -> byNode.put(permission.getPermissionNode(), permission));

            return byNode;
        });
    }

    @Override
    protected void onUpdated(UUID playerUUID) {
        if (CoreAPI.getInstance().getUserHandler().getUser(playerUUID) == null) return;

        this.updatePermissions(playerUUID);
    }

    public void updatePermissions(UUID playerUUID) {
        CoreAPI.getInstance().warning("Tried updating " + playerUUID + " permissions, but there's no API implementation.");
    }

    /**
     * Called after a rank changes, for servers that keep a copy of their players' permissions.
     */
    public void onRankUpdate(UUID rankId) {

    }

}
