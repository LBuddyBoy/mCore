package dev.minechase.core.bukkit.api;

import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.log.model.impl.punishment.PunishmentCreationLog;
import dev.minechase.core.api.log.model.impl.punishment.PunishmentRemoveLog;
import dev.minechase.core.api.punishment.PunishmentHandler;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.punishment.store.PunishmentStore;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.packet.GlobalMessagePacket;
import dev.minechase.core.bukkit.packet.PlayerMessagePacket;
import dev.minechase.core.bukkit.packet.StaffMessagePacket;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import dev.minechase.core.bukkit.util.CommandUtil;
import dev.minechase.core.velocity.packet.PlayerKickPacket;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

public class BukkitPunishmentHandler extends PunishmentHandler {

    private static final String ERROR_TAG = "Punishment Error";

    public BukkitPunishmentHandler() {
        super();
    }

    public BukkitPunishmentHandler(PunishmentStore store) {
        super(store);
    }

    public void punish(CommandSender sender, PunishmentType type, UUID targetUUID, String reason, long duration, boolean ipRelated, boolean shadow, boolean silent) {
        sender.sendMessage(CC.translate("&aPunishing " + UUIDUtils.getName(targetUUID) + ", this may take a few seconds..."));

        CorePlugin.getInstance().getUserHandler().getOrCreateAsync(targetUUID).thenAcceptBoth(this.getActivePunishmentsByType(targetUUID, type), (user, punishments) -> {
            if (type != PunishmentType.KICK && type != PunishmentType.WARN && !punishments.isEmpty()) {
                sender.sendMessage(CC.translate("<blend:&4;&c>That player is already " + type.getPlural() + ".</>"));
                return;
            }

            Punishment punishment = new Punishment(
                    CommandUtil.getSender(sender),
                    targetUUID,
                    type,
                    duration,
                    reason,
                    CorePlugin.getInstance().getServerName(),
                    (sender instanceof Player player ? player.getAddress().getHostName() : null),
                    user.getCurrentIpAddress(),
                    ipRelated,
                    shadow,
                    silent
            );

            // Only kick and announce once it is saved, so nobody is told about a punishment that doesn't exist.
            BackendCommandUtil.announceWhenSaved(sender, this.pushUpdate(punishment), "punish", user.getName(), ERROR_TAG, null, () -> this.announce(sender, user, punishment));
        }).exceptionally(throwable -> {
            BackendCommandUtil.reportFailure(sender, "punish", UUIDUtils.getName(targetUUID), ERROR_TAG, throwable);
            return null;
        });
    }

    private void announce(CommandSender sender, User user, Punishment punishment) {
        PunishmentType type = punishment.getType();
        UUID targetUUID = punishment.getTargetUUID();
        String reason = punishment.getReason();
        String action = (type == PunishmentType.KICK || type == PunishmentType.WARN ? "" : "permanently ") + type.getPlural();
        String ending = "&a for '" + reason + "'";

        if (!punishment.isPermanent()) {
            action = "temporarily " + type.getPlural();
            ending = "&a for " + TimeUtils.formatIntoDetailedString(punishment.getDuration()) + " for '" + reason + "'";
        }

        String text = CommandUtil.getSenderName(sender) + "&a " + action + " " + user.getColoredName() + ending;
        String publicText = user.getColoredName() + "&a was " + action + " by a staff member" + ending;

        if (punishment.isSentSilent()) text += " &8[S]";

        new PunishmentCreationLog(text, punishment).createLog();

        if (type == PunishmentType.MUTE || type == PunishmentType.WARN) {
            new PlayerMessagePacket(CC.translate(Arrays.asList(
                    " ",
                    "<blend:&4;&c>You have been " + type.getPlural() + " for '" + reason + "'</>",
                    "<blend:&4;&c>Duration: " + punishment.getDurationString() + "</>",
                    " "
            )), targetUUID).send();
        } else {
            new PlayerKickPacket(targetUUID, punishment.getKickMessage()).send();

            CorePlugin.getInstance().getIpHistoryHandler().fetchAlts(targetUUID, user.getCurrentIpAddress()).whenComplete((alts, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "kick", "the alts of " + user.getName(), ERROR_TAG, throwable);
                    return;
                }

                for (Alt alt : alts) {
                    new PlayerKickPacket(alt.uniqueId(), punishment.getAltKickMessage(targetUUID)).send();
                }
            });
        }

        this.broadcast(publicText, text, punishment.isSentSilent());
    }

    /**
     * Removes the player's active punishment of a type.
     */
    public void unpunish(CommandSender sender, PunishmentType type, UUID targetUUID, String reason, boolean silent) {
        sender.sendMessage(CC.translate("&aUnpunishing " + UUIDUtils.getName(targetUUID) + ", this may take a few seconds..."));

        this.getActivePunishmentsByType(targetUUID, type).whenComplete((punishments, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "unpunish", UUIDUtils.getName(targetUUID), ERROR_TAG, throwable);
                return;
            }

            if (punishments.isEmpty()) {
                sender.sendMessage(CC.translate("<blend:&4;&c>That player is not " + type.getPlural() + ".</>"));
                return;
            }

            this.unpunish(sender, punishments.getFirst(), reason, silent);
        });
    }

    public void unpunish(CommandSender sender, Punishment punishment, String reason, boolean silent) {
        UUID targetUUID = punishment.getTargetUUID();
        Punishment removed = this.parse(punishment.toDocument());

        removed.remove(CommandUtil.getSender(sender), reason);
        removed.setRemovedSilent(silent);

        CorePlugin.getInstance().getUserHandler().getOrCreateAsync(targetUUID).thenAcceptBoth(this.getActivePunishments(targetUUID), (user, active) -> {
            // The menu this came from may have been open for a while.
            if (active.stream().noneMatch(other -> other.getId().equals(punishment.getId()))) {
                sender.sendMessage(CC.translate("<blend:&4;&c>That punishment was already removed.</>"));
                return;
            }

            BackendCommandUtil.announceWhenSaved(sender, this.pushUpdate(removed), "unpunish", user.getName(), ERROR_TAG, null, () -> this.announceRemoval(sender, user, removed));
        }).exceptionally(throwable -> {
            BackendCommandUtil.reportFailure(sender, "unpunish", UUIDUtils.getName(targetUUID), ERROR_TAG, throwable);
            return null;
        });
    }

    private void announceRemoval(CommandSender sender, User user, Punishment punishment) {
        PunishmentType type = punishment.getType();
        String reason = punishment.getRemovedReason();
        String text = CommandUtil.getSenderName(sender) + "&a un" + type.getPlural() + " " + user.getColoredName() + "&a for '" + reason + "'";
        String publicText = user.getColoredName() + "&a was un" + type.getPlural() + " by a staff member for '" + reason + "'";

        if (punishment.isRemovedSilent()) text += " &8[S]";

        new PunishmentRemoveLog(text, punishment).createLog();
        this.broadcast(publicText, text, punishment.isRemovedSilent());

        if (type == PunishmentType.MUTE || type == PunishmentType.WARN) {
            new PlayerMessagePacket(
                    CC.translate("<blend:&4;&c>You have been un" + type.getPlural() + " for '" + reason + "'</>"),
                    punishment.getTargetUUID()
            ).send();
        }
    }

    /**
     * Removes many punishments at once, for console commands such as /voidbans.
     *
     * @param type   the only type to remove
     * @param filter picks from the active punishments of that type
     * @param what   what is being removed, for messages, e.g. "bans"
     */
    public void unpunishAll(CommandSender sender, PunishmentType type, Predicate<Punishment> filter, String reason, String what) {
        long startedAt = System.currentTimeMillis();

        this.fetchAllActivePunishments(type).thenCompose(punishments -> {
            List<Punishment> matching = punishments.stream().filter(filter).toList();

            return this.pushRemoveAll(matching, null, reason).thenAccept(removed -> {
                sender.sendMessage(CC.translate("&aFinished removing " + removed + " " + what + " in " + (System.currentTimeMillis() - startedAt) + " ms"));

                if (removed < matching.size()) {
                    sender.sendMessage(CC.translate("&c" + (matching.size() - removed) + " couldn't be removed. Check console, then run this again."));
                }
            });
        }).exceptionally(throwable -> {
            BackendCommandUtil.reportFailure(sender, "remove", "the " + what, ERROR_TAG, throwable);
            return null;
        });
    }

    /**
     * @param publicText for players without core.staff, who don't get to see which staff member it was
     * @param text       for staff and console
     */
    private void broadcast(String publicText, String text, boolean silent) {
        if (silent) {
            new StaffMessagePacket(CC.translate(text)).send();
        } else {
            new GlobalMessagePacket(CC.translate(publicText), CC.translate(text)).send();
        }
    }

}
