package dev.minechase.core.bukkit.command.impl.punishment;

import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import org.bukkit.command.CommandSender;

import java.util.UUID;

public interface IPunishmentCommand {

    PunishmentType getPunishmentType();

    default void punish(CommandSender sender, UUID targetUUID, String reason, long duration, boolean ipRelated, boolean shadow, boolean silent) {
        CorePlugin.getInstance().getPunishmentHandler().punish(sender, getPunishmentType(), targetUUID, reason, duration, ipRelated, shadow, silent);
    }

    default void punish(CommandSender sender, UUID targetUUID, String reason, long duration, boolean shadow, boolean silent) {
        CorePlugin.getInstance().getPunishmentHandler().punish(sender, getPunishmentType(), targetUUID, reason, duration, false, shadow, silent);
    }

    /**
     * Punishes from a command that takes an optional time: permanent without one, temporary with one.
     *
     * @param label      the command as typed; the "temp" names always need a time
     * @param input      everything typed after the player's name
     * @param permission what a permanent punishment needs. The command itself also lets in staff who may only give
     *                   temporary ones.
     */
    default void punish(CommandSender sender, AsyncCorePlayer player, String label, String input, String permission, boolean ipRelated, boolean shadow) {
        PunishmentInput parsed;

        try {
            parsed = PunishmentInput.parse(input);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage(CC.translate("<blend:&4;&c>" + exception.getMessage() + "</>"));
            return;
        }

        if (!parsed.timed() && label.toLowerCase().replaceFirst("^.*:", "").startsWith("t")) {
            sender.sendMessage(CC.translate("<blend:&4;&c>Add a time after the name, such as 30m, 7d or 1mo.</>"));
            return;
        }

        if (parsed.isPermanent() && !sender.hasPermission(permission)) {
            sender.sendMessage(CC.translate("<blend:&4;&c>You can only do this temporarily. Add a time after the name, such as 30m, 7d or 1mo.</>"));
            return;
        }

        if (!parsed.hasReason()) {
            sender.sendMessage(CC.translate("<blend:&4;&c>Add a reason after the time.</>"));
            return;
        }

        player.getUUID().whenCompleteAsyncExcept(
                uuid -> punish(sender, uuid, parsed.reason(), parsed.duration(), ipRelated, shadow, parsed.silent()),
                throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))
        );
    }

    default void unpunish(CommandSender sender, UUID targetUUID, String reason, boolean silent) {
        CorePlugin.getInstance().getPunishmentHandler().unpunish(sender, getPunishmentType(), targetUUID, reason, silent);
    }

}
