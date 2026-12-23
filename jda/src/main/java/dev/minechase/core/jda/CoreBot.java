package dev.minechase.core.jda;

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
import dev.minechase.core.api.server.TimedServerHandler;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.model.ServerType;
import dev.minechase.core.api.sync.DiscordSyncHandler;
import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.tag.KillTagHandler;
import dev.minechase.core.api.tag.TagHandler;
import dev.minechase.core.api.user.UserHandler;
import dev.minechase.core.jda.api.JDAGrantHandler;
import dev.minechase.core.jda.api.JDADiscordSyncHandler;
import dev.minechase.core.jda.command.CommandEvent;
import dev.minechase.core.jda.command.CommandHandler;
import dev.minechase.core.jda.listener.SyncListener;
import lombok.Getter;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.Compression;
import net.dv8tion.jda.api.utils.cache.CacheFlag;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

@Getter
public class CoreBot implements ICoreAPI {

    @Getter
    private static CoreBot instance;

    private final BotConfig config;
    private final JDA jda;
    private final List<IModule> modules;

    private final File dataDirectory;

    private final CommandHandler commandHandler;
    private final MongoHandler mongoHandler;
    private final UserHandler userHandler;
    private final PunishmentHandler punishmentHandler;
    private final JDAGrantHandler grantHandler;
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

    public CoreBot(BotConfig config) {
        instance = this;
        this.config = config;
        this.modules = new ArrayList<>();
        this.dataDirectory = new File(System.getProperty("user.dir"));

        try {
            this.jda = JDABuilder.createDefault(config.getString("discord.token"))
                    .enableIntents(GatewayIntent.GUILD_MEMBERS, GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MESSAGES)
                    .disableCache(CacheFlag.MEMBER_OVERRIDES, CacheFlag.VOICE_STATE)
                    .setBulkDeleteSplittingEnabled(false)
                    .setCompression(Compression.NONE)
                    .addEventListeners(new CommandEvent(), new SyncListener())
                    .setActivity(Activity.of(Activity.ActivityType.WATCHING, config.getString("discord.status")))
                    .setStatus(OnlineStatus.ONLINE) // Set the bot's status
                    .build();

            this.jda.awaitReady();

            CoreAPI.start(this);

            CommonsAPI.start(new SimpleCommonsAPI(new RedisHandler(
                    config.getString("redis.channel"),
                    config.getInt("redis.channel-id"),
                    config.getInt("redis.backend-channel-id"),
                    config.getString("redis.host"),
                    config.getInt("redis.port"),
                    config.getString("redis.password")
            ), new UUIDCache()));

            this.modules.addAll(Arrays.asList(
                    this.commandHandler = new CommandHandler(),
                    this.mongoHandler = new MongoHandler(
                            config.getString("mongo.host"),
                            config.getInt("mongo.port"),
                            config.getBoolean("mongo.auth.enabled"),
                            config.getString("mongo.auth.username"),
                            config.getString("mongo.auth.password"),
                            config.getString("mongo.auth.database"),
                            config.getString("mongo.database"),
                            config.getString("mongo.uri")
                    ),
                    this.userHandler = new UserHandler(),
                    this.rankHandler = new RankHandler(),
                    this.grantHandler = new JDAGrantHandler(),
                    this.punishmentHandler = new PunishmentHandler(),
                    this.serverHandler = new TimedServerHandler(),
                    this.logHandler = new LogHandler(),
                    this.ipHistoryHandler = new IPHistoryHandler(),
                    this.permissionHandler = new PermissionHandler(),
                    this.prefixHandler = new PrefixHandler(),
                    this.reportHandler = new ReportHandler(),
                    this.tagHandler = new TagHandler(),
                    this.killTagHandler = new KillTagHandler(),
                    this.noteHandler = new NoteHandler(),
                    this.discordSyncHandler = new JDADiscordSyncHandler(),
                    this.websiteSyncHandler = new WebsiteSyncHandler(),
                    this.chatHandler = new ChatHandler(),
                    this.seasonVaultHandler = new SeasonVaultHandler(),
                    this.seasonWrappedHandler = new SeasonWrappedHandler()
            ));

            CommonsAPI.getInstance().getRedisHandler().load();
            CommonsAPI.getInstance().getUUIDCache().load();

            this.modules.forEach(IModule::load);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> modules.forEach(IModule::unload)));

        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public Guild getGuild() {
        return CoreBot.getInstance().getJda().getGuildById(this.config.getString("discord.guild-id"));
    }

    public InputStream getResourceAsStream(String name) {
        return getClass().getClassLoader().getResourceAsStream(name);
    }

    @Override
    public String getServerName() {
        return "JDA";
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

        localServer.setServerType(ServerType.JDA);
        localServer.setHost("localhost");
        localServer.setPort(-1);
        localServer.setPlayerCount(0);
        localServer.setMaxPlayers(getGuild().getMaxMembers());
        localServer.setStoppedAt(0L);
        localServer.setGroups(this.getLocalServerGroups());
        localServer.setPlayers(new ArrayList<>());

        this.getServerHandler().publishLocalServer();
    }

    @Override
    public boolean isProxy() {
        return false;
    }

    @Override
    public void info(String msg) {
        System.out.println(msg);
    }

    @Override
    public void warning(String msg) {
        System.out.println(msg);
    }
}