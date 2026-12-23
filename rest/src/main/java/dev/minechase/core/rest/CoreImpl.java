package dev.minechase.core.rest;

import com.mongodb.client.MongoClient;
import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.ICommonsAPI;
import dev.lbuddyboy.commons.api.SimpleCommonsAPI;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.api.mongo.MongoHandler;
import dev.lbuddyboy.commons.api.redis.RedisHandler;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.ICoreAPI;
import dev.minechase.core.api.chat.ChatHandler;
import dev.minechase.core.api.grant.GrantHandler;
import dev.minechase.core.api.iphistory.IPHistoryHandler;
import dev.minechase.core.api.log.LogHandler;
import dev.minechase.core.api.note.NoteHandler;
import dev.minechase.core.api.permission.PermissionHandler;
import dev.minechase.core.api.prefix.PrefixHandler;
import dev.minechase.core.api.punishment.PunishmentHandler;
import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.report.ReportHandler;
import dev.minechase.core.api.season.SeasonVaultHandler;
import dev.minechase.core.api.season.SeasonWrappedHandler;
import dev.minechase.core.api.server.ServerHandler;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.model.ServerType;
import dev.minechase.core.api.server.packet.ServerUpdatePacket;
import dev.minechase.core.api.sync.DiscordSyncHandler;
import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.tag.KillTagHandler;
import dev.minechase.core.api.tag.TagHandler;
import dev.minechase.core.api.user.UserHandler;
import dev.minechase.core.rest.api.SpringServerHandler;
import dev.minechase.core.rest.api.SpringSyncHandler;
import dev.minechase.core.rest.config.AppConfig;
import dev.minechase.core.rest.config.RedisConfig;
import dev.minechase.core.rest.service.AccountService;
import lombok.Getter;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

@Getter
public class CoreImpl implements ICoreAPI, IModule {

    @Getter
    private static CoreImpl instance;

    private final List<IModule> modules = new ArrayList<>();

    private final AccountService accountService;
    private final AppConfig config;
    private final RedisConfig redisConfig;

    private final MongoHandler mongoHandler;
    private final UserHandler userHandler;
    private final PunishmentHandler punishmentHandler;
    private final GrantHandler grantHandler;
    private final RankHandler rankHandler;
    private final ServerHandler serverHandler;
    private final LogHandler logHandler;
    private final IPHistoryHandler ipHistoryHandler;
    private final PermissionHandler permissionHandler;
    private final ReportHandler reportHandler;
    private final PrefixHandler prefixHandler;
    private final TagHandler tagHandler;
    private final KillTagHandler killTagHandler;
    private final NoteHandler noteHandler;
    private final DiscordSyncHandler discordSyncHandler;
    private final WebsiteSyncHandler websiteSyncHandler;
    private final ChatHandler chatHandler;
    private final SeasonVaultHandler seasonVaultHandler;
    private final SeasonWrappedHandler seasonWrappedHandler;

    public CoreImpl(AccountService accountService, AppConfig config, RedisConfig redisConfig) {
        this.accountService = accountService;
        this.config = config;
        this.redisConfig = redisConfig;
        instance = this;

        this.modules.addAll(Arrays.asList(
                this.mongoHandler = new MongoHandler(
                        "localhost",
                        27017,
                        false,
                        "",
                        "",
                        "admin",
                        this.config.getMongoDatabase(),
                        this.config.getMongoUri()
                ),
                this.userHandler = new UserHandler(),
                this.rankHandler = new RankHandler(),
                this.grantHandler = new GrantHandler(),
                this.punishmentHandler = new PunishmentHandler(),
                this.serverHandler = new SpringServerHandler(),
                this.logHandler = new LogHandler(),
                this.ipHistoryHandler = new IPHistoryHandler(),
                this.permissionHandler = new PermissionHandler(),
                this.prefixHandler = new PrefixHandler(),
                this.reportHandler = new ReportHandler(),
                this.tagHandler = new TagHandler(),
                this.killTagHandler = new KillTagHandler(),
                this.noteHandler = new NoteHandler(),
                this.discordSyncHandler = new DiscordSyncHandler(),
                this.websiteSyncHandler = new SpringSyncHandler(this.accountService),
                this.chatHandler = new ChatHandler(),
                this.seasonVaultHandler = new SeasonVaultHandler(),
                this.seasonWrappedHandler = new SeasonWrappedHandler()
        ));
    }

    public InputStream getResourceAsStream(String name) {
        return getClass().getClassLoader().getResourceAsStream(name);
    }

    @Override
    public String getServerName() {
        return "Website";
    }

    @Override
    public List<String> getLocalServerGroups() {
        return Arrays.asList("GLOBAL");
    }

    @Override
    public RedisHandler getRedisHandler() {
        return CommonsAPI.getInstance().getRedisHandler();
    }

    @Override
    public void updateLocalServer() {
        CoreServer localServer = this.getServerHandler().getLocalServer();

        localServer.setServerType(ServerType.SPRING);
        localServer.setHost("localhost");
        localServer.setPort(-1);
        localServer.setPlayerCount(0);
        localServer.setMaxPlayers(0);
        localServer.setStoppedAt(0L);
        localServer.setGroups(this.getLocalServerGroups());
        localServer.setPlayers(new ArrayList<>());

        new ServerUpdatePacket(localServer).send();
    }

    @Override
    public boolean isProxy() {
        return false;
    }


    @Override
    public void load() {

        RedisHandler redisHandler = new RedisHandler(
                this.redisConfig.getChannel(),
                this.redisConfig.getDatabaseId(),
                this.redisConfig.getBackendId(),
                this.redisConfig.getHost(),
                this.redisConfig.getPort(),
                this.redisConfig.getAuthPassword()
        );
        CommonsAPI.start(new SimpleCommonsAPI(redisHandler, new UUIDCache()));

        CommonsAPI.getInstance().getRedisHandler().load();
        CommonsAPI.getInstance().getUUIDCache().load();
        this.modules.forEach(IModule::load);

        System.out.println(CoreAPI.getInstance().getServerName() + " Started ");
    }

    @Override
    public void unload() {
        // Marks the website offline, so its uptime doesn't keep counting while it's stopped.
        if (this.serverHandler.getServersCollection() != null) this.serverHandler.unload();
    }
}
