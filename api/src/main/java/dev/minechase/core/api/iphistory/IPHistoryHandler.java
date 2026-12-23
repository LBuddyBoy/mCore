package dev.minechase.core.api.iphistory;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendRetry;
import dev.minechase.core.api.backend.IPHistoryStore;
import dev.minechase.core.api.backend.MongoIPHistoryStore;
import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.iphistory.model.HistoricalIP;
import dev.minechase.core.api.log.model.impl.IPChangedLog;
import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

@Getter
public class IPHistoryHandler implements IModule {

    private final IPHistoryStore store;
    private volatile boolean loaded;

    public IPHistoryHandler() {
        this(new MongoIPHistoryStore());
    }

    public IPHistoryHandler(IPHistoryStore store) {
        this.store = store;
    }

    @Override
    public void load() {
        this.store.prepare();
        this.loaded = true;
    }

    @Override
    public void unload() {

    }

    /**
     * @return the IPs a player joined from, by IP
     */
    public CompletableFuture<Map<String, HistoricalIP>> getHistoricalIps(UUID playerUUID) {
        return this.store.fetchAll(playerUUID).thenApply(ips -> ips.stream().collect(Collectors.toMap(
                HistoricalIP::getIpAddress,
                Function.identity(),
                // Two servers may have created an entry for the same IP at the same moment.
                (first, second) -> first.getLogins().size() >= second.getLogins().size() ? first : second
        )));
    }

    public CompletableFuture<HistoricalIP> getHistoricalIP(UUID playerUUID, String ipAddress) {
        return this.getHistoricalIps(playerUUID).thenApply(ips -> ips.get(ipAddress));
    }

    /**
     * @param ipAddress the player's current IP. If it is null, nobody is found.
     * @return the other players who last joined from the same IP
     */
    public CompletableFuture<List<Alt>> fetchAlts(UUID playerUUID, String ipAddress) {
        return ipAddress == null ? CompletableFuture.completedFuture(List.of()) : this.store.fetchAlts(playerUUID, ipAddress);
    }

    /**
     * Saves a login from another IP than last time, in the background.
     */
    public void applyChange(UUID playerUUID, String ipAddress) {
        this.addLogin(playerUUID, ipAddress, true).thenAccept(ip -> {
            if (ip != null) new IPChangedLog(ip).createLog();
        });
    }

    /**
     * Saves a login in the background.
     */
    public void applyLogin(UUID playerUUID, String ipAddress) {
        this.addLogin(playerUUID, ipAddress, false);
    }

    /**
     * @return null if it couldn't be saved
     */
    private CompletableFuture<HistoricalIP> addLogin(UUID playerUUID, String ipAddress, boolean changed) {
        long loginAt = System.currentTimeMillis();

        return BackendRetry.run(() -> this.store.addLogin(playerUUID, ipAddress, loginAt, changed)).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't save a login of " + playerUUID + " to " + this.store.getSource() + ", so it is missing from their IP history: " + throwable);
            return null;
        });
    }

}
