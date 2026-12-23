package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.component.FancyBuilder;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.sync.SyncHandler;
import dev.minechase.core.api.sync.model.SyncLink;
import dev.minechase.core.api.sync.model.WebsiteSyncInformation;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.packet.PlayerMessagePacket;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

@CommandAlias("sync")
public class SyncCommand extends BaseCommand {

    private static final String ERROR_TAG = "Sync Error";

    @Default
    public void def(Player sender) {
        sender.sendMessage(CC.blend("Options: discord, website", "&2", "&a"));
    }

    @Subcommand("website")
    public void website(Player sender) {
        this.sendCode(sender, CorePlugin.getInstance().getWebsiteSyncHandler(), code -> List.of(
                "&eStep #1 &fHead over to https://steelpvp.com/sync",
                "&eStep #2 &fCreate an account if you haven't",
                "&eStep #3 &fEnter this code: " + code,
                " ",
                "&fAfter doing this your website account will be synced",
                "&fto your Minecraft Account!"
        ));
    }

    @Subcommand("discord")
    public void discord(Player sender) {
        this.sendCode(sender, CorePlugin.getInstance().getDiscordSyncHandler(), code -> List.of(
                "&eStep #1 &fJoin https://steelpvp.com/discord",
                "&eStep #2 &fGo to #sync",
                "&eStep #3 &fType /sync " + code,
                " ",
                "&fAfter doing this your discord account will be synced",
                "&fto your Minecraft Account!"
        ));
    }

    @Subcommand("reset website")
    @CommandPermission("core.command.sync.reset")
    @CommandCompletion("@players")
    public void resetWeb(CommandSender sender, @Name("player") AsyncCorePlayer player) {
        player.getUUID().whenCompleteAsyncExcept(targetUUID -> {
            CorePlugin.getInstance().getWebsiteSyncHandler().getSyncInformation(targetUUID).whenComplete((information, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "check", player.getName() + "'s account", ERROR_TAG, throwable);
                    return;
                }

                if (information == null) {
                    sender.sendMessage(CC.translate("<blend:&4;&c>" + player.getName() + " isn't synced to a website account.</>"));
                    return;
                }

                this.resetWeb(sender, player.getName(), information);
            });
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));
    }

    private void resetWeb(CommandSender sender, String playerName, WebsiteSyncInformation information) {
        CorePlugin.getInstance().getWebsiteSyncHandler().pushUnlink(information).whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "reset", playerName + "'s account", ERROR_TAG, throwable);
                return;
            }

            sender.sendMessage(CC.translate("<blend:&2;&a>" + playerName + " is no longer synced to a website account.</>"));
            new PlayerMessagePacket(Arrays.asList(
                    "&cYour account is no longer synced with " + information.getWebsiteUserId()
            ), information.getPlayerUUID()).send();
        });
    }

    /**
     * Shows a player how to sync, with their code. They keep the same code until it is used.
     */
    private void sendCode(Player sender, SyncHandler<? extends SyncLink> syncHandler, IntFunction<List<String>> steps) {
        syncHandler.getSyncInformation(sender.getUniqueId()).whenComplete((information, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "check", "your account", ERROR_TAG, throwable);
                return;
            }

            if (information != null) {
                new FancyBuilder("<blend:&4;&c>Your account is already synced to: '" + information.getAccountId() + "'</> &7[Click to copy]")
                        .hover("&aClick to copy id")
                        .click(ClickEvent.Action.SUGGEST_COMMAND, information.getAccountId())
                        .send(sender);
                return;
            }

            syncHandler.createCode(sender.getUniqueId()).whenComplete((code, codeThrowable) -> {
                if (codeThrowable != null) {
                    BackendCommandUtil.reportFailure(sender, "create", "your sync code", ERROR_TAG, codeThrowable);
                    return;
                }

                sender.sendMessage(" ");
                sender.sendMessage(CC.translate("<blend:&6;&e>&lHow to Sync Account</>"));
                steps.apply(code.getCode()).forEach(line -> sender.sendMessage(CC.translate(line)));
                sender.sendMessage(" ");
            });
        });
    }

}
