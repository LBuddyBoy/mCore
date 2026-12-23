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

    public CoreServer(Document document) {
        super(document);
        this.name = document.getString("name");
        this.host = document.getString("host");
        this.port = document.getInteger("port");
        this.playerCount = document.getInteger("playerCount");
        this.maxPlayers = document.getInteger("maxPlayers");
        this.seasonVaultSize = document.getInteger("seasonVaultSize", 0);
        this.startedAt = document.getLong("startedAt");
        this.stoppedAt = document.getLong("stoppedAt");
        this.whitelisted = document.getBoolean("whitelisted");
        this.queuePaused = document.getBoolean("queuePaused");
        this.usingSeasonVault = document.getBoolean("usingSeasonVault", false);
        this.chatMuted = document.getBoolean("chatMuted", false);
        this.slowChatDelay = document.get("slowChatDelay", 0L);
        this.players.addAll(document.getList("players", String.class, new ArrayList<>()).stream().map(UUID::fromString).toList());
        this.groups.addAll(document.getList("groups", String.class, new ArrayList<>()));
        this.serverType = ServerType.valueOf(document.getString("serverType"));
    }

    @Override
    public Document toDocument() {
        return new Document()
                .append("name", this.name)
                .append("host", this.host)
                .append("port", this.port)
                .append("whitelisted", this.whitelisted)
                .append("queuePaused", this.queuePaused)
                .append("playerCount", this.playerCount)
                .append("maxPlayers", this.maxPlayers)
                .append("startedAt", this.startedAt)
                .append("stoppedAt", this.stoppedAt)
                .append("groups", this.groups)
                .append("seasonVaultSize", this.seasonVaultSize)
                .append("usingSeasonVault", this.usingSeasonVault)
                .append("chatMuted", this.chatMuted)
                .append("slowChatDelay", this.slowChatDelay)
                .append("serverType", this.serverType.name())
                .append("players", this.players.stream().map(UUID::toString).toList());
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
        return this.startedAt > 0 && this.stoppedAt <= 0;
    }

    public boolean isOffline() {
        return this.stoppedAt > 0;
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

    /**
     * @return the last time this server was marked online or offline
     */
    public long getLastStatusChange() {
        return Math.max(this.startedAt, this.stoppedAt);
    }

    public ServerStatus getStatus() {
        return isOffline() ? ServerStatus.OFFLINE : isQueuePaused() ? ServerStatus.PAUSED : isWhitelisted() ? ServerStatus.WHITELISTED : ServerStatus.ONLINE;
    }

    public void markOnline() {
        this.startedAt = System.currentTimeMillis();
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
