package dev.minechase.core.api.server;

import dev.lbuddyboy.commons.api.data.impl.RedisDataStorage;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendStartup;
import dev.minechase.core.api.backend.StoreHandler;
import dev.minechase.core.api.packet.GlobalLogPacket;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.model.QueuePlayer;
import dev.minechase.core.api.server.model.ServerHeartbeat;
import dev.minechase.core.api.server.model.ServerType;
import dev.minechase.core.api.server.packet.QueuePlayerRemovePacket;
import dev.minechase.core.api.server.packet.QueuePlayerUpdatePacket;
import dev.minechase.core.api.server.packet.ServerHeartbeatPacket;
import dev.minechase.core.api.server.store.MongoServerStore;
import dev.minechase.core.api.server.store.ServerStore;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.util.UUIDUtils;
import lombok.AccessLevel;
import lombok.Getter;
import org.bson.Document;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every server on the network, and the players waiting to join them.
 * <p>
 * {@link ServerStore} keeps the details that rarely change, and a server only saves its own when they do. Who is online
 * goes to the other servers in heartbeats. Those and the queues are kept on Redis, not in the database.
 */
@Getter
public class ServerHandler extends StoreHandler<ServerStore> {

    private static final long SAVE_RETRY_DELAY = 30_000L;
    private static final long REFRESH_DELAY = 10_000L;

    private final Map<String, CoreServer> servers = new ConcurrentHashMap<>();
    private final Map<UUID, QueuePlayer> queuePlayers = new ConcurrentHashMap<>();
    private final RedisDataStorage<UUID, String> playerLocationStorage = new RedisDataStorage<>("playerLocations", UUID.class, String.class, true);
    @Getter(AccessLevel.NONE)
    private final RedisDataStorage<String, ServerHeartbeat> heartbeatStorage = new RedisDataStorage<>("serverHeartbeats", String.class, ServerHeartbeat.class, true);
    @Getter(AccessLevel.NONE)
    private final RedisDataStorage<UUID, QueuePlayer> queueStorage = new RedisDataStorage<>("queuePlayers", UUID.class, QueuePlayer.class, true);

    /**
     * Guards the fields below, which are about this server's own entry.
     */
    @Getter(AccessLevel.NONE)
    private final Object localLock = new Object();
    @Getter(AccessLevel.NONE)
    private Document savedDetails;
    @Getter(AccessLevel.NONE)
    private boolean savingDetails, stopped;
    @Getter(AccessLevel.NONE)
    private long nextSaveAt, nextRefreshAt;

    /**
     * Completes (never exceptionally) when this server's newest queue change is done.
     */
    @Getter(AccessLevel.NONE)
    private CompletableFuture<Void> lastQueueChange = CompletableFuture.completedFuture(null);

    public ServerHandler() {
        this(new MongoServerStore());
    }

    public ServerHandler(ServerStore store) {
        super(store);
    }

    @Override
    protected void loadData() {
        BackendStartup.load("servers", this.store.getSource(), this.store::fetchAll).forEach(server -> this.servers.put(server.getName(), server));

        this.heartbeatStorage.loadAllMap().values().forEach(heartbeat -> {
            CoreServer server = this.getServer(heartbeat.getServerName());

            if (server != null) server.updateHeartbeat(heartbeat, heartbeat.getSentAt());
        });
        this.queuePlayers.putAll(this.queueStorage.loadAllMap());
        this.servers.values().forEach(CoreServer::updatePositions);

        CoreServer saved = this.getLocalServer();

        if (saved != null) {
            this.savedDetails = getOwnDetails(saved);
            saved.markOnline();
            return;
        }

        this.createLocalServer();
    }

    @Override
    public void unload() {
        CoreServer server = this.getLocalServer();
        if (server == null) return;

        synchronized (this.localLock) {
            this.stopped = true;
            server.markOffline();
            this.sendHeartbeat(server);
        }
    }

    public CoreServer getServer(String name) {
        return this.servers.get(name);
    }

    public void createLocalServer() {
        CoreServer server = new CoreServer(CoreAPI.getInstance().getServerName());

        server.setServerType(ServerType.NONE);
        server.markOnline();

        this.servers.put(server.getName(), server);
        // Also saves the server and tells the others about it.
        CoreAPI.getInstance().updateLocalServer();

        new GlobalLogPacket(Arrays.asList(
                "================================",
                "New Server Created!",
                "Name: " + server.getName(),
                "Host: " + server.getHost() + ":" + server.getPort(),
                "Players: " + server.getPlayerCount() + "/" + server.getMaxPlayers(),
                "Status: " + server.getStatus().name(),
                "Type: " + server.getServerType().name(),
                "================================"
        )).send();
    }

    public CoreServer getLocalServer() {
        return this.servers.get(CoreAPI.getInstance().getServerName());
    }

    private boolean isLocal(String serverName) {
        return serverName.equals(CoreAPI.getInstance().getServerName());
    }

    /**
     * Sends this server's heartbeat, and saves its details if they changed. Call it often, after updating
     * {@link #getLocalServer()}.
     */
    public void publishLocalServer() {
        CoreServer server = this.getLocalServer();
        if (server == null) return;

        synchronized (this.localLock) {
            if (this.stopped) return;

            this.saveChangedDetails(server);
            this.sendHeartbeat(server);
        }
    }

    private void sendHeartbeat(CoreServer server) {
        ServerHeartbeat heartbeat = server.toHeartbeat();

        server.setLastSeenAt(heartbeat.getSentAt());
        this.heartbeatStorage.save(server.getName(), heartbeat);
        new ServerHeartbeatPacket(heartbeat).send();
    }

    private void saveChangedDetails(CoreServer server) {
        CoreServer snapshot = new CoreServer(server.toDocument());
        Document details = getOwnDetails(snapshot);

        if (this.savingDetails || details.equals(this.savedDetails) || System.currentTimeMillis() < this.nextSaveAt) return;

        this.savingDetails = true;
        this.store.save(snapshot).whenComplete((ignored, throwable) -> {
            synchronized (this.localLock) {
                this.savingDetails = false;

                if (throwable == null) {
                    this.savedDetails = details;
                } else {
                    this.nextSaveAt = System.currentTimeMillis() + SAVE_RETRY_DELAY;
                }
            }

            if (throwable != null) {
                CoreAPI.getInstance().warning("Couldn't save this server's details to " + this.store.getSource() + ". Trying again in "
                        + SAVE_RETRY_DELAY / 1000 + " seconds. (" + throwable + ")");
            }
        });
    }

    /**
     * @return the details only the server itself changes
     */
    private static Document getOwnDetails(CoreServer server) {
        Document details = server.toDocument();
        details.remove("queuePaused");

        return details;
    }

    /**
     * Handles a heartbeat packet.
     */
    public void receiveHeartbeat(ServerHeartbeat heartbeat) {
        if (this.isLocal(heartbeat.getServerName())) return;

        CoreServer server = this.getServer(heartbeat.getServerName());

        if (server == null) {
            this.refreshServers();
            return;
        }

        server.updateHeartbeat(heartbeat, System.currentTimeMillis());
    }

    /**
     * Loads the servers again, because one is running that this server doesn't know. It may have missed a packet.
     */
    private void refreshServers() {
        synchronized (this.localLock) {
            if (System.currentTimeMillis() < this.nextRefreshAt) return;

            this.nextRefreshAt = System.currentTimeMillis() + REFRESH_DELAY;
        }

        this.store.fetchAll().thenAccept(found -> found.forEach(this::updateServer)).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't reload the servers from " + this.store.getSource() + ": " + throwable);
            return null;
        });
    }

    /**
     * Handles an update packet. Only updates this server's cache.
     */
    public void updateServer(CoreServer server) {
        CoreServer current = this.servers.putIfAbsent(server.getName(), server);

        if (current == null) return;

        if (this.isLocal(server.getName())) {
            // This server knows its own details best. Only its queue is changed from elsewhere.
            current.setQueuePaused(server.isQueuePaused());
            return;
        }

        current.updateDetails(server);
    }

    /**
     * Handles a delete packet. Only updates this server's cache.
     */
    public void unregisterServer(CoreServer server) {
        this.servers.remove(server.getName());
    }

    /**
     * Pauses or resumes a server's queue and tells every server. If it can't be saved, the future fails and nothing changes.
     */
    public CompletableFuture<Void> pushQueuePaused(CoreServer server, boolean paused) {
        return this.store.setQueuePaused(server.getName(), paused).thenRun(() -> server.setQueuePaused(paused));
    }

    /**
     * Deletes a server and tells every server. If it can't be deleted, the future fails and nothing changes.
     */
    public CompletableFuture<Void> pushDelete(CoreServer server) {
        return this.store.delete(server).thenRunAsync(() -> this.heartbeatStorage.delete(server.getName()), CoreAPI.POOL);
    }

    /*
    Queue Section
     */

    public void removeFromQueue(UUID playerUUID) {
        QueuePlayer player = this.getQueuePlayer(playerUUID);

        if (player == null) {
            return;
        }

        this.changeQueue(() -> {
            this.queueStorage.delete(playerUUID);
            new QueuePlayerRemovePacket(player).send();
        });
    }

    public void addToQueue(UUID playerUUID, CoreServer server) {
        User user = CoreAPI.getInstance().getUserHandler().getUser(playerUUID);

        this.pushQueuePlayer(new QueuePlayer(
                playerUUID,
                UUIDUtils.getName(playerUUID),
                server.getName(),
                user.getRank().getWeight(),
                0L,
                0L,
                server.getQueuePlayers().size() + 1
        ));
    }

    /**
     * Saves a new or changed queue player on Redis, then tells every server.
     */
    public void pushQueuePlayer(QueuePlayer player) {
        QueuePlayer snapshot = new QueuePlayer(player.toDocument());

        this.changeQueue(() -> {
            this.queueStorage.save(snapshot.getPlayerUUID(), snapshot);
            new QueuePlayerUpdatePacket(snapshot).send();
        });
    }

    /**
     * One change at a time, in order, so leaving one queue and joining another can't end up the wrong way around.
     */
    private synchronized void changeQueue(Runnable change) {
        this.lastQueueChange = this.lastQueueChange.thenRunAsync(change, CoreAPI.POOL).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't change a queue: " + throwable);
            return null;
        });
    }

    public boolean isQueued(UUID playerUUID) {
        return this.queuePlayers.containsKey(playerUUID);
    }

    public QueuePlayer getQueuePlayer(UUID playerUUID) {
        return this.queuePlayers.get(playerUUID);
    }

    public List<QueuePlayer> getQueuePlayers() {
        return this.queuePlayers.values().stream().toList();
    }

    public List<QueuePlayer> getQueuePlayers(CoreServer server) {
        return this.getQueuePlayers().stream().filter(player -> player.getQueueName().equalsIgnoreCase(server.getName())).toList();
    }

    /**
     * Handles an update packet. Only updates this server's cache; use {@link #pushQueuePlayer} to change a queue.
     */
    public void updateQueuePlayer(QueuePlayer player) {
        QueuePlayer previous = this.queuePlayers.put(player.getPlayerUUID(), player);

        if (previous != null) updatePositions(previous);
        updatePositions(player);
    }

    /**
     * Handles a remove packet. Only updates this server's cache; use {@link #removeFromQueue} to change a queue.
     */
    public void removeQueuePlayer(QueuePlayer player) {
        this.queuePlayers.remove(player.getPlayerUUID());
        updatePositions(player);
    }

    /**
     * Counts the places in a player's queue again.
     */
    private static void updatePositions(QueuePlayer player) {
        CoreServer server = player.getServer();

        if (server != null) server.updatePositions();
    }

    public void reboot() {

    }

    public int getGlobalCount() {
        int counts = 0;

        for (CoreServer server : this.servers.values()) {
            if (server.getName().contains("Proxy")) continue;
            if (server.getName().equalsIgnoreCase("JDA")) continue;

            counts += server.getPlayerCount();
        }

        return counts;
    }

}
