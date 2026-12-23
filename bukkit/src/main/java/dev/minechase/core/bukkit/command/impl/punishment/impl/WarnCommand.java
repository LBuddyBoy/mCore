package dev.minechase.core.bukkit.command.impl.punishment.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Syntax;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.bukkit.command.impl.punishment.IPunishmentCommand;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import org.bukkit.command.CommandSender;

public class WarnCommand extends BaseCommand implements IPunishmentCommand {

    @Override
    public PunishmentType getPunishmentType() {
        return PunishmentType.WARN;
    }

    @CommandAlias("warn|tempwarn|twarn")
    @CommandPermission("core.command.warn|core.command.tempwarn")
    @CommandCompletion("@players 30m|1h|1d|7d|30d|perm <reason>")
    @Syntax("<player> [time] <reason> [-s]")
    public void warn(CommandSender sender, @Name("player") AsyncCorePlayer player, @Name("reason") String input) {
        punish(sender, player, this.getExecCommandLabel(), input, "core.command.warn", false, false);
    }

}
