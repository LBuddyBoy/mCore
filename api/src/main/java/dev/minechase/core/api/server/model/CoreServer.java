package dev.minechase.core.api.server.model;

import com.google.common.collect.ImmutableList;
import dev.minechase.core.api.CoreAPI;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.server.packet.ServerRebootPacket;
import lombok.*;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@RequiredArgsConstructor
public class CoreServer extends Documented {

    /**
     * A server that hasn't sent a heartbeat for this long has crashed or lost its connection.
     */
    private static final long HEARTBEAT_TIMEOUT = 15_000L;

    private final String name;
    private String host;
    private int port, playerCount, maxPlayers, seasonVaultSize;
    private long startedAt, stoppedAt;
    private boolean whitelisted, queuePaused, usingSeasonVault, chatMuted;
    /**
     * Seconds between messages while slow chat is on, or 0 when it is off.
     */
    private long slowChatDelay;
    private List<String> groups = new ArrayList<>();
    private List<UUID> players = new ArrayList<>();
    private ServerType serverType;

    /**
     * When this server last heard from it.
     */
    private long lastSeenAt;

    public CoreServer(Document document) {
        super(document);
        this.name = document.getString("name");
        this.host = document.getString("host");
        this.port = document.getInteger("port");
        this.maxPlayers = document.getInteger("maxPlayers");
        this.seasonVaultSize = document.getInteger("seasonVaultSize", 0);
        this.whitelisted = document.getBoolean("whitelisted");
        this.queuePaused = document.getBoolean("queuePaused", false);
        this.usingSeasonVault = document.getBoolean("usingSeasonVault", false);
        this.groups.addAll(document.getList("groups", String.class, new ArrayList<>()));
        this.serverType = ServerType.valueOf(document.getString("serverType"));
    }

    /**
     * Only the details that are saved. What changes all the time is in {@link #toHeartbeat()}.
     */
    @Override
    public Document toDocument() {
        return new Document()
                .append("name", this.name)
                .append("host", this.host)
                .append("port", this.port)
                .append("whitelisted", this.whitelisted)
                .append("queuePaused", this.queuePaused)
                .append("maxPlayers", this.maxPlayers)
                .append("groups", new ArrayList<>(this.groups))
                .append("seasonVaultSize", this.seasonVaultSize)
                .append("usingSeasonVault", this.usingSeasonVault)
                .append("serverType", (this.serverType == null ? ServerType.NONE : this.serverType).name());
    }

    /**
     * Takes over the saved details of a newer copy, and leaves what heartbeats fill in as it is.
     */
    public void updateDetails(CoreServer newer) {
        this.host = newer.host;
        this.port = newer.port;
        this.whitelisted = newer.whitelisted;
        this.queuePaused = newer.queuePaused;
        this.maxPlayers = newer.maxPlayers;
        this.groups = newer.groups;
        this.seasonVaultSize = newer.seasonVaultSize;
        this.usingSeasonVault = newer.usingSeasonVault;
        this.serverType = newer.serverType;
    }

    public ServerHeartbeat toHeartbeat() {
        return new ServerHeartbeat(this.name, System.currentTimeMillis(), this.startedAt, this.stoppedAt,
                this.playerCount, this.players, this.chatMuted, this.slowChatDelay);
    }

    /**
     * @param seenAt when it arrived, by this server's own clock
     */
    public void updateHeartbeat(ServerHeartbeat heartbeat, long seenAt) {
        this.startedAt = heartbeat.getStartedAt();
        this.stoppedAt = heartbeat.getStoppedAt();
        this.playerCount = heartbeat.getPlayerCount();
        this.players = heartbeat.getPlayers();
        this.chatMuted = heartbeat.isChatMuted();
        this.slowChatDelay = heartbeat.getSlowChatDelay();
        this.lastSeenAt = seenAt;
    }

    /**
     * @return 0 while the server is offline, also if it crashed
     */
    public int getPlayerCount() {
        return this.isOnline() ? this.playerCount : 0;
    }

    /**
     * @return nobody while the server is offline, also if it crashed
     */
    public List<UUID> getPlayers() {
        return this.isOnline() ? this.players : List.of();
    }

    public boolean isTemplate() {
        return this.name.startsWith("template-");
    }

    public boolean isInstance() {
        return this.name.startsWith("mini-");
    }

    public void updatePositions() {
        int position = 1;

        for (QueuePlayer player : this.getSortedQueuePlayers()) {
            player.setPosition(position++);
        }

    }

    public List<QueuePlayer> getQueuePlayers() {
        return CoreAPI.getInstance().getServerHandler().getQueuePlayers(this);
    }

    public List<QueuePlayer> getSortedQueuePlayers() {
        return this.getQueuePlayers().stream().sorted(Comparator.comparingInt(QueuePlayer::getPriority)).toList();
    }

    public int getQueueSize() {
        return this.getQueuePlayers().size();
    }

    public boolean isOnline() {
        return this.startedAt > 0 && this.stoppedAt <= 0 && System.currentTimeMillis() - this.lastSeenAt < HEARTBEAT_TIMEOUT;
    }

    public boolean isOffline() {
        return !this.isOnline();
    }

    /**
     * @return when an offline server stopped or was last heard from, or 0 if nobody knows
     */
    public long getOfflineSince() {
        return this.stoppedAt > 0 ? this.stoppedAt : this.lastSeenAt;
    }

    public boolean isHub() {
        return isHubName(this.name);
    }

    public static boolean isHubName(String name) {
        return name.toLowerCase().startsWith("hub-");
    }

    public boolean isChatSlowed() {
        return this.slowChatDelay > 0;
    }

    public ServerStatus getStatus() {
        return isOffline() ? ServerStatus.OFFLINE : isQueuePaused() ? ServerStatus.PAUSED : isWhitelisted() ? ServerStatus.WHITELISTED : ServerStatus.ONLINE;
    }

    public void markOnline() {
        this.startedAt = System.currentTimeMillis();
        this.lastSeenAt = this.startedAt;
        this.stoppedAt = 0L;
        this.playerCount = 0;
        this.players = new ArrayList<>();
    }

    public void markOffline() {
        this.stoppedAt = System.currentTimeMillis();
        this.startedAt = 0L;
        this.playerCount = 0;
        this.players = new ArrayList<>();
    }

    public void reboot() {
        new ServerRebootPacket(this.name).send();
    }

}
