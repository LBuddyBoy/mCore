package dev.minechase.core.bukkit.command.impl.punishment.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Syntax;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.command.impl.punishment.IPunishmentCommand;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BanCommand extends BaseCommand implements IPunishmentCommand {

    @Override
    public PunishmentType getPunishmentType() {
        return PunishmentType.BAN;
    }

    @CommandAlias("ban|banish|tempban|tban")
    @CommandPermission("core.command.ban|core.command.tempban")
    @CommandCompletion("@players 30m|1h|1d|7d|30d|perm <reason>")
    @Syntax("<player> [time] <reason> [-s]")
    public void ban(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("reason") String input) {
        punish(sender, player, this.getExecCommandLabel(), input, "core.command.ban", false, false);
    }

    @CommandAlias("ipban|ipbanish")
    @CommandPermission("core.command.ipban")
    @CommandCompletion("@players 30m|1h|1d|7d|30d|perm <reason>")
    @Syntax("<player> [time] <reason> [-s]")
    public void ipBan(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("reason") String input) {
        punish(sender, player, this.getExecCommandLabel(), input, "core.command.ipban", true, false);
    }

    @CommandAlias("unban|pardon|unbanish")
    @CommandPermission("core.command.unban")
    @CommandCompletion("@players <reason>")
    public void remove(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("reason {-s}") String reason) {
        player.getUUID().whenCompleteAsyncExcept(uuid -> {
            String actualReason = reason == null ? "None specified" : reason;

            unpunish(sender, uuid, actualReason, actualReason.contains("-s"));
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));
    }

    @CommandAlias("voidbans")
    @CommandPermission("core.command.voidbans")
    public void voidbans(CommandSender sender, @Name("reason") String reason) {
        if (sender instanceof Player) {
            return;
        }

        sender.sendMessage(CC.translate("&aVoiding bans..."));

        CorePlugin.getInstance().getPunishmentHandler().unpunishAll(sender, PunishmentType.BAN, punishment -> true, reason, "bans");
    }

}
