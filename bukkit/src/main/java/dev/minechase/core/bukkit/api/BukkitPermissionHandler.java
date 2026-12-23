package dev.minechase.core.bukkit.api;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IExpirable;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.backend.player.PlayerDocumentStore;
import dev.minechase.core.api.permission.PermissionHandler;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class BukkitPermissionHandler extends PermissionHandler {

    private static final long RETRY_SECONDS = 30;

    public BukkitPermissionHandler() {
        super();
    }

    public BukkitPermissionHandler(PlayerDocumentStore<ScopedPermission> store) {
        super(store);
    }

    @Override
    public void updatePermissions(UUID playerUUID) {
        this.getPermissions(playerUUID).exceptionally(throwable -> {
            // Still give the player what their ranks have, and add their own permissions once they load.
            CoreAPI.getInstance().warning("Couldn't load the permissions of " + UUIDUtils.getName(playerUUID) + " from " + this.getStore().getSource()
                    + ". Trying again in " + RETRY_SECONDS + " seconds. (" + throwable + ")");
            CompletableFuture.delayedExecutor(RETRY_SECONDS, TimeUnit.SECONDS, CoreAPI.POOL).execute(() -> {
                if (Bukkit.getPlayer(playerUUID) != null) this.updatePermissions(playerUUID);
            });

            return Map.of();
        }).whenCompleteAsync((permissionMap, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                return;
            }

            Player player = Bukkit.getPlayer(playerUUID);
            User user = CorePlugin.getInstance().getUserHandler().getUser(playerUUID);

            if (player == null) {
                CoreAPI.getInstance().warning("Tried updating " + UUIDUtils.getName(playerUUID) + " permissions, but they aren't online.");
                return;
            }

            if (user == null) {
                CoreAPI.getInstance().warning("Tried updating " + UUIDUtils.getName(playerUUID) + " permissions, but couldn't find their profile.");
                return;
            }

            List<ScopedPermission> permissions = permissionMap.values().stream().filter(IExpirable::isActive).filter(IScoped::isValidLocal).toList();

            for (PermissionAttachmentInfo attachmentInfo : player.getEffectivePermissions()) {
                if (attachmentInfo.getAttachment() == null) continue;

                attachmentInfo.getAttachment().getPermissions().forEach((permission, value) -> attachmentInfo.getAttachment().unsetPermission(permission));
            }

            PermissionAttachment attachment = player.addAttachment(CorePlugin.getInstance());

            if (player.isOp()) attachment.setPermission("op", true);

            for (ScopedPermission permission : permissions) {
                attachment.setPermission(permission.getPermissionNode(), true);
            }

            if (user.getActiveRanks().isEmpty()) {
                CoreAPI.getInstance().warning("Tried updating " + UUIDUtils.getName(playerUUID) + " permissions, but couldn't find a rank.");
                return;
            }

            for (ScopedPermission permission : user.getActiveRankPermissions()) {
                attachment.setPermission(permission.getPermissionNode(), true);
            }
        });
    }

    @Override
    public void onRankUpdate(UUID rankId) {
        for (User user : CorePlugin.getInstance().getUserHandler().getUsers().values()) {
            if (Bukkit.getPlayer(user.getUniqueId()) == null || user.getActiveRanks().stream().noneMatch(rank -> isOrInherits(rank, rankId))) continue;

            // Its weight may have changed too, which decides the rank shown.
            user.updateActiveGrant().whenComplete((grant, throwable) -> this.updatePermissions(user.getUniqueId()));
        }
    }

    private static boolean isOrInherits(Rank rank, UUID rankId) {
        return rank.getId().equals(rankId) || rank.getValidInheritedRanks().contains(rankId);
    }
}
