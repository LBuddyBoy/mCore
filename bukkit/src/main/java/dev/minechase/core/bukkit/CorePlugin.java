package dev.minechase.core.bukkit;

import dev.iiahmed.disguise.DisguiseManager;
import dev.lbuddyboy.commons.CommonsPlugin;
import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.mongo.MongoHandler;
import dev.lbuddyboy.commons.api.redis.RedisHandler;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.ICoreAPI;
import dev.minechase.core.api.api.IdentifiedModel;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.backend.StoreBacked;
import dev.minechase.core.api.chat.model.ChatSettings;
import dev.minechase.core.api.iphistory.IPHistoryHandler;
import dev.minechase.core.api.log.LogHandler;
import dev.minechase.core.api.note.NoteHandler;
import dev.minechase.core.api.note.model.Note;
import dev.minechase.core.api.prefix.PrefixHandler;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.report.model.Report;
import dev.minechase.core.api.season.SeasonVaultHandler;
import dev.minechase.core.api.season.SeasonWrappedHandler;
import dev.minechase.core.api.season.model.SeasonVault;
import dev.minechase.core.api.season.model.SeasonWrapped;
import dev.minechase.core.api.server.ServerGroups;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.model.ServerType;
import dev.minechase.core.api.sync.DiscordSyncHandler;
import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.sync.model.SyncInformation;
import dev.minechase.core.api.sync.model.WebsiteSyncInformation;
import dev.minechase.core.api.tag.KillTagHandler;
import dev.minechase.core.api.tag.TagHandler;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.vote.store.MongoVoteStore;
import dev.minechase.core.api.vote.store.VoteStore;
import dev.minechase.core.bukkit.api.*;
import dev.minechase.core.bukkit.api.hook.CorePlaceholderHook;
import dev.minechase.core.bukkit.command.CommandHandler;
import dev.minechase.core.bukkit.listener.*;
import dev.minechase.core.bukkit.mod.ModModeHandler;
import dev.minechase.core.bukkit.packet.StaffMessagePacket;
import dev.minechase.core.bukkit.reclaim.ReclaimHandler;
import dev.minechase.core.bukkit.settings.SettingsHandler;
import dev.minechase.core.bukkit.task.QueuePlayerTask;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.chat.ApiChatStore;
import dev.minechase.core.client.document.ApiDocumentStore;
import dev.minechase.core.client.iphistory.ApiIPHistoryStore;
import dev.minechase.core.client.log.ApiLogStore;
import dev.minechase.core.client.player.ApiGrantStore;
import dev.minechase.core.client.player.ApiPlayerDocumentStore;
import dev.minechase.core.client.player.ApiPunishmentStore;
import dev.minechase.core.client.season.ApiSeasonStore;
import dev.minechase.core.client.server.ApiServerStore;
import dev.minechase.core.client.sync.ApiSyncStore;
import dev.minechase.core.client.user.ApiUserStore;
import dev.minechase.core.client.vote.ApiVoteStore;
import dev.minechase.core.velocity.packet.PlayerSendToServerPacket;
import lombok.Getter;
import org.bson.Document;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

@Getter
public class CorePlugin extends JavaPlugin implements ICoreAPI {

    @Getter
    private static CorePlugin instance;

    private final List<IModule> modules = new ArrayList<>();

    private CommandHandler commandHandler;
    /**
     * Only connected while a system on this server uses Mongo, see {@link #needsMongo()}.
     */
    private MongoHandler mongoHandler;
    private VoteStore voteStore;
    private BukkitUserHandler userHandler;
    private BukkitPunishmentHandler punishmentHandler;
    private BukkitGrantHandler grantHandler;
    private RankHandler rankHandler;
    /**
     * Null unless backend.enabled is true in config.yml.
     */
    private BackendClient backendClient;
    private SettingsHandler settingsHandler;
    private BukkitServerHandler serverHandler;
    private LogHandler logHandler;
    private IPHistoryHandler ipHistoryHandler;
    private BukkitPermissionHandler permissionHandler;
    private PrefixHandler prefixHandler;
    private KillTagHandler killTagHandler;
    private TagHandler tagHandler;
    private NoteHandler noteHandler;
    private DiscordSyncHandler discordSyncHandler;
    private WebsiteSyncHandler websiteSyncHandler;
    private BukkitReportHandler reportHandler;
    private BukkitChatHandler chatHandler;
    private ModModeHandler modModeHandler;
    private RebootHandler rebootHandler;
    private WhitelistHandler whitelistHandler;
    private TipHandler tipHandler;
    private ReclaimHandler reclaimHandler;
    private SeasonVaultHandler seasonVaultHandler;
    private SeasonWrappedHandler seasonWrappedHandler;

    @Override
    public void onEnable() {
        instance = this;

        String motd = Bukkit.getServer().getMotd();

        if (motd.equalsIgnoreCase("A Minecraft Server") || motd.isBlank()) {
            this.getLogger().info("=========================");
            this.getLogger().info("Update your MOTD in server.properties to the server name.");
            this.getLogger().info("=========================");
            Bukkit.shutdown();
            return;
        }

        this.saveDefaultConfig();

        CoreAPI.start(this);

        this.loadModules();
        this.loadListeners();
        this.loadTasks();

        new StaffMessagePacket(CC.translate(Arrays.asList(
                "&7&m------------------------",
                "&6" + getServerName() + " &eis now &aonline&e!",
                "&7&m------------------------"
        ))).send();
    }

    @Override
    public void onDisable() {
        if (this.serverHandler.isRebooted()) {
            new StaffMessagePacket(CC.translate(Arrays.asList(
                    "&7&m------------------------",
                    "&6" + getServerName() + " &eis now &4rebooting&e!",
                    "&7&m------------------------"
            ))).send();
        } else {
            new StaffMessagePacket(CC.translate(Arrays.asList(
                    "&7&m------------------------",
                    "&6" + getServerName() + " &eis now &coffline&e!",
                    "&7&m------------------------"
            ))).send();
        }

        this.modules.forEach(IModule::unload);

        if (this.backendClient != null) this.backendClient.shutdown();
    }

    /**
     * @return true if config.yml sets backend.sources.<system> to "api" (and the backend is enabled)
     */
    public boolean usesBackendFor(String system) {
        return this.backendClient != null && "api".equalsIgnoreCase(this.getConfig().getString("backend.sources." + system, "mongo"));
    }

    /**
     * @param system the name used both in backend.sources and in the backend's URLs, e.g. "kill-tags"
     */
    private <T extends Documented & IdentifiedModel> ApiDocumentStore<T> backendStore(String system, Function<Document, T> parser) {
        return new ApiDocumentStore<>(this.backendClient, system, parser);
    }

    public boolean isUsingSeasonVault() {
        return this.getConfig().getBoolean("seasonVault.enabled", false);
    }

    public int getSeasonVaultSlots() {
        return this.getConfig().getInt("seasonVault.slots", 1);
    }

    @Override
    public String getServerName() {
        return Bukkit.getServer().getMotd();
    }

    @Override
    public List<String> getLocalServerGroups() {
        List<String> groups = ServerGroups.normalize(this.getConfig().getStringList("serverGroups"));

        return groups.isEmpty() ? ServerGroups.getDefaults(CoreServer.isHubName(this.getServerName())) : groups;
    }

    public RedisHandler getRedisHandler() {
        return CommonsAPI.getInstance().getRedisHandler();
    }

    @Override
    public void updateLocalServer() {
        CoreServer localServer = this.getServerHandler().getLocalServer();

        localServer.setServerType(ServerType.BUKKIT);
        localServer.setHost(this.getConfig().getString("host", "localhost"));
        localServer.setPort(this.getServer().getPort());
        localServer.setPlayerCount(this.getServer().getOnlinePlayers().size());
        localServer.setMaxPlayers(this.getServer().getMaxPlayers());
        localServer.setStoppedAt(0L);
        localServer.setGroups(this.getLocalServerGroups());
        localServer.setPlayers(Bukkit.getOnlinePlayers().stream().map(Entity::getUniqueId).toList());
        localServer.setWhitelisted(this.getServer().hasWhitelist());
        localServer.setUsingSeasonVault(this.isUsingSeasonVault());
        localServer.setSeasonVaultSize(this.getSeasonVaultSlots());

        // Chat loads after the servers, so there are no settings yet the first time.
        ChatSettings chat = this.chatHandler == null ? null : this.chatHandler.getLocalSettings();

        if (chat != null) {
            localServer.setChatMuted(chat.isMuted());
            localServer.setSlowChatDelay(chat.isSlowed() ? chat.getSlowDelay() : 0L);
        }

        this.getServerHandler().publishLocalServer();
    }

    @Override
    public boolean isProxy() {
        return false;
    }

    private void loadModules() {
        DisguiseManager.initialize(this, true);
        DisguiseManager.getProvider().allowOverrideChat(false);

        CommonsPlugin.getInstance().getPlaceholderHandler().registerProvider(new CorePlaceholderHook());

        if (this.getConfig().getBoolean("backend.enabled", false)) {
            this.backendClient = new BackendClient(
                    this.getConfig().getString("backend.url"),
                    this.getConfig().getString("backend.api-key"),
                    this.getServerName()
            );
        }

        this.mongoHandler = new MongoHandler(
                getConfig().getString("mongo.host"),
                getConfig().getInt("mongo.port"),
                getConfig().getBoolean("mongo.auth.enabled"),
                getConfig().getString("mongo.auth.username"),
                getConfig().getString("mongo.auth.password"),
                getConfig().getString("mongo.auth.database"),
                getConfig().getString("mongo.database"),
                getConfig().getString("mongo.uri")
        );
        this.voteStore = this.usesBackendFor("votes") ? new ApiVoteStore(this.backendClient) : new MongoVoteStore();
        this.modules.addAll(Arrays.asList(
                this.commandHandler = new CommandHandler(),
                this.userHandler = this.usesBackendFor("users") ? new BukkitUserHandler(new ApiUserStore(this.backendClient)) : new BukkitUserHandler(),
                this.rankHandler = this.usesBackendFor("ranks") ? new RankHandler(this.backendStore("ranks", Rank::new)) : new RankHandler(),
                this.grantHandler = this.usesBackendFor("grants") ? new BukkitGrantHandler(new ApiGrantStore(this.backendClient)) : new BukkitGrantHandler(),
                this.punishmentHandler = this.usesBackendFor("punishments") ? new BukkitPunishmentHandler(new ApiPunishmentStore(this.backendClient)) : new BukkitPunishmentHandler(),
                this.serverHandler = this.usesBackendFor("servers") ? new BukkitServerHandler(new ApiServerStore(this.backendClient)) : new BukkitServerHandler(),
                this.settingsHandler = new SettingsHandler(),
                this.logHandler = this.usesBackendFor("logs") ? new LogHandler(new ApiLogStore(this.backendClient)) : new LogHandler(),
                this.ipHistoryHandler = this.usesBackendFor("ip-history") ? new IPHistoryHandler(new ApiIPHistoryStore(this.backendClient)) : new IPHistoryHandler(),
                this.permissionHandler = this.usesBackendFor("permissions") ? new BukkitPermissionHandler(new ApiPlayerDocumentStore<>(this.backendClient, "permissions", ScopedPermission::new)) : new BukkitPermissionHandler(),
                this.prefixHandler = this.usesBackendFor("prefixes") ? new PrefixHandler(this.backendStore("prefixes", Prefix::new)) : new PrefixHandler(),
                this.tagHandler = this.usesBackendFor("tags") ? new TagHandler(this.backendStore("tags", Tag::new)) : new TagHandler(),
                this.killTagHandler = this.usesBackendFor("kill-tags") ? new KillTagHandler(this.backendStore("kill-tags", KillTag::new)) : new KillTagHandler(),
                this.reportHandler = this.usesBackendFor("reports") ? new BukkitReportHandler(this.backendStore("reports", Report::new)) : new BukkitReportHandler(),
                this.noteHandler = this.usesBackendFor("notes") ? new NoteHandler(new ApiPlayerDocumentStore<>(this.backendClient, "notes", Note::new)) : new NoteHandler(),
                this.discordSyncHandler = this.usesBackendFor("sync") ? new DiscordSyncHandler(new ApiSyncStore<>(this.backendClient, "discord", SyncInformation::new)) : new DiscordSyncHandler(),
                this.websiteSyncHandler = this.usesBackendFor("sync") ? new WebsiteSyncHandler(new ApiSyncStore<>(this.backendClient, "website", WebsiteSyncInformation::new)) : new WebsiteSyncHandler(),
                this.chatHandler = this.usesBackendFor("chat") ? new BukkitChatHandler(new ApiChatStore(this.backendClient)) : new BukkitChatHandler(),
                this.seasonVaultHandler = this.usesBackendFor("seasons") ? new SeasonVaultHandler(new ApiSeasonStore<>(this.backendClient, "season-vaults", SeasonVault::new)) : new SeasonVaultHandler(),
                this.seasonWrappedHandler = this.usesBackendFor("seasons") ? new SeasonWrappedHandler(new ApiSeasonStore<>(this.backendClient, "season-wrapped", SeasonWrapped::new)) : new SeasonWrappedHandler(),
                this.modModeHandler = new ModModeHandler(),
                this.rebootHandler = new RebootHandler(),
                this.whitelistHandler = new WhitelistHandler(),
                this.tipHandler = new TipHandler(),
                this.reclaimHandler = new ReclaimHandler()
        ));

        if (this.needsMongo()) {
            this.modules.addFirst(this.mongoHandler);
        } else {
            this.info("Every system uses the backend API, so this server doesn't connect to Mongo.");
        }

        this.modules.forEach(IModule::load);
        this.hookCommonsNPCs();
    }

    /**
     * @return true if any system on this server still reads or saves in Mongo itself
     */
    private boolean needsMongo() {
        return this.voteStore.ownsData() || this.modules.stream().anyMatch(module -> module instanceof StoreBacked<?> backed && backed.getStore().ownsData());
    }

    /**
     * NPCs and holograms live in Commons now. Route the npc "send to server" action
     * through our proxy messaging and move any npc/hologram files saved by older
     * versions of mCore into the Commons folder.
     */
    private void hookCommonsNPCs() {
        CommonsPlugin commons = CommonsPlugin.getInstance();

        commons.getNpcHandler().setServerSender((player, server) -> new PlayerSendToServerPacket(player.getUniqueId(), server).send());
    }

    private void loadTasks() {
        new QueuePlayerTask();
    }

    private void loadListeners() {
        this.getServer().getPluginManager().registerEvents(new CoreListener(), this);
        this.getServer().getPluginManager().registerEvents(new PunishmentListener(), this);
        this.getServer().getPluginManager().registerEvents(new UserListener(), this);
        this.getServer().getPluginManager().registerEvents(new TotpListener(), this);
        this.getServer().getPluginManager().registerEvents(new ChatListener(), this);
        if (Bukkit.getPluginManager().getPlugin("Votifier") != null) this.getServer().getPluginManager().registerEvents(new VoteListener(this.voteStore), this);
    }

    @Override
    public void warning(String msg) {
        this.getLogger().warning(msg);
    }

    @Override
    public void info(String msg) {
        this.getLogger().info(msg);
    }

    @Override
    public void debug(String msg) {
        if (this.getConfig().getBoolean("debug", false)) this.getLogger().info("[Debug] " + msg);
    }
}
