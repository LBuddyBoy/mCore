package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.bukkit.contexts.OnlinePlayer;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.util.FilterUtil;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.settings.model.impl.ChatSpySetting;
import dev.minechase.core.bukkit.settings.model.impl.PrivateMessageSetting;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public class MessageCommand extends BaseCommand {

    @CommandAlias("msg|message|m|pm|w|whisper|dm|directmessage|privatemessage|im|instantmessage")
    @CommandCompletion("@players")
    public static void def(CommandSender sender, @Name("player") OnlinePlayer target, @Name("message") String message) {
        User targetUser = CorePlugin.getInstance().getUserHandler().getUsers().get(target.getPlayer().getUniqueId());

        if (targetUser == null) {
            sender.sendMessage(CC.translate("&c[Message Error] Could not find that player."));
            return;
        }

        PrivateMessageSetting privateMessageSetting = CorePlugin.getInstance().getSettingsHandler().getSetting(PrivateMessageSetting.class);

        if (sender instanceof Player senderPlayer) {
            if (FilterUtil.isDisallowed(message)) {
                sender.sendMessage(CC.translate("&c[Filter] A message you sent was filtered."));
                return;
            }

            User senderUser = CorePlugin.getInstance().getUserHandler().getUsers().get(senderPlayer.getUniqueId());

            if (targetUser.getBlockedPlayers().contains(target.getPlayer().getUniqueId())) {
                sender.sendMessage(CC.translate("&c[Message Error] That player has you blocked."));
                return;
            }

            if (senderUser.getBlockedPlayers().contains(target.getPlayer().getUniqueId())) {
                sender.sendMessage(CC.translate("&c[Message Error] You have that player blocked."));
                return;
            }

            if (!privateMessageSetting.isEnabled(targetUser.getUniqueId())) {
                sender.sendMessage(CC.translate("&c[Message Error] That player has their private messages toggled."));
                return;
            }

            if (!privateMessageSetting.isEnabled(senderUser.getUniqueId())) {
                sender.sendMessage(CC.translate("&c[Message Error] You have your private messages off. &7(/tpm)"));
                return;
            }

            CorePlugin.getInstance().getPunishmentHandler().getActivePunishmentsByType(senderUser.getUniqueId(), PunishmentType.MUTE).whenCompleteAsync((punishments, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "check", "whether you are muted", "Message Error", throwable);
                    return;
                }

                if (!punishments.isEmpty()) {
                    Punishment punishment = punishments.getFirst();

                    sender.sendMessage(CC.translate(punishment.getKickMessage()));
                    return;
                }

                String additionTarget = target.getPlayer().getServer() == senderPlayer.getServer() ? "" : "&e[" + CorePlugin.getInstance().getServerName() + "]";
                String additionSender = target.getPlayer().getServer() == senderPlayer.getServer() ? "" : "&e[" + CorePlugin.getInstance().getServerName() + "]";

                target.getPlayer().sendMessage(CC.translate(String.format("%s &7(From %s&7): %s", additionTarget, senderUser.getColoredName(), message)));
                senderPlayer.sendMessage(CC.translate(String.format("%s &7(To %s&7): %s", additionSender, targetUser.getColoredName(), message)));

                senderUser.getLocalMetadata().setUUID("lastMessaged", targetUser.getUniqueId());
                targetUser.getLocalMetadata().setUUID("lastMessaged", senderPlayer.getUniqueId());

                targetUser.save();
                senderUser.save();

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.hasPermission("core.command.chatspy")) continue;

                    ChatSpySetting chatSpySetting = CorePlugin.getInstance().getSettingsHandler().getSetting(ChatSpySetting.class);

                    if (!chatSpySetting.isEnabled(player.getUniqueId())) continue;

                    player.sendMessage(CC.translate(String.format("&7(%s -> %s&7): &f%s", senderUser.getColoredName(), targetUser.getColoredName(), CC.stripColor(message))));
                }
            });
        } else {
            target.getPlayer().sendMessage(CC.translate(String.format("%s &7(From %s&7): %s", "", "&4&lCONSOLE", message)));
        }
    }

    @CommandAlias("reply|r")
    public void def(Player sender, @Name("message") String message) {
        User senderUser = CorePlugin.getInstance().getUserHandler().getUsers().get(sender.getUniqueId());
        UUID target = senderUser.getLocalMetadata().getUUID("lastMessaged");

        if (FilterUtil.isDisallowed(message)) {
            sender.sendMessage(CC.translate("&c[Filter] A message you sent was filtered."));
            return;
        }

        if (target == null) {
            sender.sendMessage(CC.translate("&c[Message Error] You do not have a person to reply to."));
            return;
        }

        Player targetPlayer = Bukkit.getPlayer(target);

        if (targetPlayer == null) {
            sender.sendMessage(CC.translate("&c[Message Error] Last reply is no longer online."));
            return;
        }

        def(sender, new OnlinePlayer(targetPlayer), message);
    }

    @CommandAlias("togglemessages|togglepms|togglemsgs|tpms|tpm")
    public void def(Player sender) {
        PrivateMessageSetting setting = CorePlugin.getInstance().getSettingsHandler().getSetting(PrivateMessageSetting.class);

        setting.toggle(sender.getUniqueId());

        sender.sendMessage(CC.translate("&a[Messages]&f You will " + (setting.isEnabled(sender.getUniqueId()) ? "&anow" : "&cno longer") + "&f receive messages."));
    }

}