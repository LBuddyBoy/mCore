package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.api.util.TimeDuration;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.api.MultiScope;
import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.log.model.impl.grant.GrantRemoveLog;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.menu.ViewGrantsMenu;
import dev.minechase.core.bukkit.menu.ViewPermissionsMenu;
import dev.minechase.core.bukkit.menu.grant.GrantRankMenu;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class GrantsCommand extends BaseCommand {

    @CommandAlias("grants")
    @CommandPermission("core.command.grants")
    @CommandCompletion("@players")
    public void grants(Player sender, @Name("player") AsyncCorePlayer player) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            sender.sendMessage(CC.translate("&aLoading " + player.getName() + "'s rank grants, this may take a few seconds..."));

            CorePlugin.getInstance().getGrantHandler().getSortedGrants(uuid).whenCompleteAsync(((grants, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "load", player.getName() + "'s grants", "Grant Error", throwable);
                    return;
                }

                new ViewGrantsMenu(uuid, grants).openMenu(sender);
            }));

        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));

    }

    @CommandAlias("pgrants")
    @CommandPermission("core.command.grants")
    @CommandCompletion("@players")
    public void pgrants(Player sender, @Name("player") AsyncCorePlayer player) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            sender.sendMessage(CC.translate("&aLoading " + player.getName() + "'s permission grants, this may take a few seconds..."));

            CorePlugin.getInstance().getPermissionHandler().getPermissions(uuid).whenCompleteAsync(((permissions, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "load", player.getName() + "'s permissions", "Grant Error", throwable);
                    return;
                }

                new ViewPermissionsMenu(uuid, permissions.values().stream().toList()).openMenu(sender);
            }));

        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));

    }

    @CommandAlias("grant")
    @CommandCompletion("@players")
    @CommandPermission("core.command.grant")
    public void grant(Player sender, @Name("player") AsyncCorePlayer player) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            new GrantRankMenu(uuid).openMenu(sender);
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));

    }

    @CommandAlias("ogrant")
    @CommandCompletion("@players @ranks @durations @scopes")
    @CommandPermission("core.command.grant")
    public static void ogrant(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("rank") Rank rank, @Name("duration") TimeDuration duration, @Name("scopes") MultiScope scope, @Name("reason") String reason) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            CorePlugin.getInstance().getGrantHandler().grant(sender, uuid, rank, scope.getScopes(), duration.transform(), reason);
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));

    }

    @CommandAlias("odelgrant")
    @CommandCompletion("@players @ranks <reason>")
    @CommandPermission("core.command.grant")
    public static void odelgrant(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("rank") Rank rank, @Name("reason") String reason) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            sender.sendMessage(CC.translate("&aDeleting " + player.getName() + "'s " + rank.getName() + " rank grants, this may take a few seconds..."));

            CorePlugin.getInstance().getGrantHandler().getSortedGrants(uuid).whenCompleteAsync(((grants, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "load", player.getName() + "'s grants", "Grant Error", throwable);
                    return;
                }

                UUID removedBy = sender instanceof Player senderPlayer ? senderPlayer.getUniqueId() : null;

                for (Grant grant : grants) {
                    if (grant.isRemoved() || !grant.getRankId().equals(rank.getId())) continue;

                    CorePlugin.getInstance().getGrantHandler().pushRemove(grant, removedBy, reason).whenComplete((removed, failure) -> {
                        if (failure != null) {
                            BackendCommandUtil.reportFailure(sender, "remove", player.getName() + "'s '" + rank.getName() + "' grant", "Grant Error", failure);
                            return;
                        }

                        new GrantRemoveLog(removed).createLog();
                    });
                }
            }));

        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));
    }

    @CommandAlias("pgrant")
    @CommandCompletion("@players <permission> @durations @scopes")
    @CommandPermission("core.command.pgrant")
    public void pgrant(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("permission") String permission, @Name("duration") TimeDuration duration, @Name("scopes") MultiScope scope, @Name("reason") String reason) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            CorePlugin.getInstance().getGrantHandler().grantPermission(sender, uuid, permission, scope.getScopes(), duration.transform(), reason);
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));

    }

}
