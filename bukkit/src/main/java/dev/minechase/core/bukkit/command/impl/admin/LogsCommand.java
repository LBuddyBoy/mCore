package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.menu.ViewLogsMenu;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import org.bukkit.entity.Player;

@CommandAlias("logs")
@CommandPermission("core.command.logs")
public class LogsCommand extends BaseCommand {

    @Subcommand("checkall")
    public void query(Player sender) {
        this.open(sender, LogQuery.builder().build());
    }

    @Subcommand("fixall")
    @CommandPermission("op")
    public void fixall(Player sender) {
        CoreAPI.getInstance().getLogHandler().deleteLogs(CoreLogType.PUNISHMENT_REMOVED).whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "delete", "the PUNISHMENT_REMOVED logs", "Log Error", throwable);
                return;
            }

            sender.sendMessage(CC.translate("&aDeleted every PUNISHMENT_REMOVED log."));
        });
    }

    @Subcommand("check target")
    @CommandCompletion("@players @servers")
    public void checkplayer(Player sender, @Name("player") AsyncCorePlayer player, @Name("server") @Optional CoreServer server) {
        player.getUUID().whenCompleteAsyncExcept(
                uuid -> this.open(sender, LogQuery.builder().target(uuid).server(server == null ? null : server.getName()).build()),
                throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))
        );
    }

    @Subcommand("check sender")
    @CommandCompletion("@players @servers")
    public void checkSender(Player sender, @Name("player") AsyncCorePlayer player, @Name("server") @Optional CoreServer server) {
        player.getUUID().whenCompleteAsyncExcept(
                uuid -> this.open(sender, LogQuery.builder().sender(uuid).server(server == null ? null : server.getName()).build()),
                throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))
        );
    }

    private void open(Player sender, LogQuery query) {
        sender.sendMessage(CC.translate("&aLoading logs..."));

        CoreAPI.getInstance().getLogHandler().findLogs(query).whenComplete((logs, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "load", "the logs", "Log Error", throwable);
                return;
            }

            new ViewLogsMenu(query, logs).openMenu(sender);
        });
    }

}
