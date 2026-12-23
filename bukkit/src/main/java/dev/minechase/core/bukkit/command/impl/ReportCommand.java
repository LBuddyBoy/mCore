package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.report.model.Report;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.menu.ViewReportsMenu;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.packet.ReportCreatePacket;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class ReportCommand extends BaseCommand {

    @CommandAlias("reports")
    @CommandPermission("core.command.reports")
    public void reports(Player sender) {
        new ViewReportsMenu().openMenu(sender);
    }

    @CommandAlias("report")
    @CommandCompletion("@players <reason>")
    public void report(Player sender, @Name("target") AsyncCorePlayer player, @Name("reason") String reason) {
        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());
        long cooldown = user.getPersistentMetadata().getLong("report_cooldown");

        if (cooldown > System.currentTimeMillis()) {
            sender.sendMessage(CC.translate("<blend:&4;&c>You cannot report for " + TimeUtils.formatIntoDetailedString(cooldown - System.currentTimeMillis()) + ".</>"));
            return;
        }

        player.getUUID().whenCompleteAsyncExcept(targetUUID -> {
            Report report = new Report(sender.getUniqueId(), CorePlugin.getInstance().getServerName(), reason, targetUUID);

            this.send(sender, user, report, "Successfully reported " + player.getName() + "!");
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));
    }

    @CommandAlias("helpop|request")
    @CommandCompletion("<reason>")
    public void helpop(Player sender, @Name("reason") String reason) {
        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());
        long cooldown = user.getPersistentMetadata().getLong("request_cooldown");

        if (cooldown > System.currentTimeMillis()) {
            sender.sendMessage(CC.translate("<blend:&4;&c>You cannot request for " + TimeUtils.formatIntoDetailedString(cooldown - System.currentTimeMillis()) + ".</>"));
            return;
        }

        Report report = new Report(sender.getUniqueId(), CorePlugin.getInstance().getServerName(), reason);

        this.send(sender, user, report, "Successfully requested for help! Our staff will assist you shortly.");
    }

    /**
     * Saves a report, then shows it to staff.
     */
    private void send(Player sender, User user, Report report, String success) {
        String cooldownKey = report.getType() + "_cooldown";

        // Right away, so it can't be sent twice while it saves.
        user.getPersistentMetadata().setLong(cooldownKey, System.currentTimeMillis() + 60_000L);

        CorePlugin.getInstance().getReportHandler().pushUpdate(report).whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                user.getPersistentMetadata().setLong(cooldownKey, 0L);
                BackendCommandUtil.reportFailure(sender, "send", "your " + report.getType(), "Report Error", throwable);
                return;
            }

            new ReportCreatePacket(report).send();
            user.save();
            sender.sendMessage(CC.translate("<blend:&2;&a>" + success + "</>"));
        });
    }

    @CommandAlias("reportgo")
    @CommandPermission(CoreConstants.STAFF_PERM)
    public void reportGo(Player sender, @Name("report") String uuidString) {
        UUID id = UUID.fromString(uuidString);
        Report report = CorePlugin.getInstance().getReportHandler().getReports().get(id);

        if (report == null) return;

        if (CorePlugin.getInstance().getServerName().equalsIgnoreCase(report.getServer())) {
            Player target = Bukkit.getPlayer(report.getSenderUUID());

            if (target == null) {
                sender.sendMessage(CC.translate("&cThat player is not online."));
                return;
            }

            sender.teleport(target);
            return;
        }

        sender.chat("/server " + report.getServer());
    }


}
