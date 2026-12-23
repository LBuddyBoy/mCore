package dev.minechase.core.api;

import dev.lbuddyboy.commons.api.mongo.MongoHandler;
import dev.lbuddyboy.commons.api.redis.RedisHandler;
import dev.minechase.core.api.chat.ChatHandler;
import dev.minechase.core.api.grant.GrantHandler;
import dev.minechase.core.api.iphistory.IPHistoryHandler;
import dev.minechase.core.api.log.LogHandler;
import dev.minechase.core.api.note.NoteHandler;
import dev.minechase.core.api.permission.PermissionHandler;
import dev.minechase.core.api.prefix.PrefixHandler;
import dev.minechase.core.api.punishment.PunishmentHandler;
import dev.minechase.core.api.report.ReportHandler;
import dev.minechase.core.api.season.SeasonVaultHandler;
import dev.minechase.core.api.season.SeasonWrappedHandler;
import dev.minechase.core.api.server.ServerHandler;
import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.sync.DiscordSyncHandler;
import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.tag.KillTagHandler;
import dev.minechase.core.api.tag.TagHandler;
import dev.minechase.core.api.user.UserHandler;

import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

public interface ICoreAPI {

    String getServerName();
    List<String> getLocalServerGroups();
    MongoHandler getMongoHandler();
    RedisHandler getRedisHandler();
    PunishmentHandler getPunishmentHandler();
    GrantHandler getGrantHandler();
    NoteHandler getNoteHandler();
    RankHandler getRankHandler();
    PermissionHandler getPermissionHandler();
    IPHistoryHandler getIpHistoryHandler();
    SeasonVaultHandler getSeasonVaultHandler();
    SeasonWrappedHandler getSeasonWrappedHandler();
    ServerHandler getServerHandler();
    DiscordSyncHandler getDiscordSyncHandler();
    WebsiteSyncHandler getWebsiteSyncHandler();
    PrefixHandler getPrefixHandler();
    ChatHandler getChatHandler();
    ReportHandler getReportHandler();
    TagHandler getTagHandler();
    KillTagHandler getKillTagHandler();
    LogHandler getLogHandler();
    UserHandler getUserHandler();
    void updateLocalServer();

    boolean isProxy();

    default boolean isHytale() {
        return false;
    }

    /**
     * @return every hub, the emptiest first and the offline ones last
     */
    default List<CoreServer> getHubs() {
        return this.getServerHandler().getServers().values().stream().filter(CoreServer::isHub)
                .sorted(Comparator.comparing(CoreServer::isOffline).thenComparingInt(CoreServer::getPlayerCount)).toList();
    }

    default void info(String msg) {}

    /**
     * Verbose logging; only printed when debug logging is turned on (bukkit: "debug: true" in config.yml).
     */
    default void debug(String msg) {}
    default void warning(String msg) {}

}
