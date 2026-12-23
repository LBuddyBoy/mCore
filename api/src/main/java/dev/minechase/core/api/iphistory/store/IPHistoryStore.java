package dev.minechase.core.api.iphistory.store;

import dev.minechase.core.api.backend.BackendStore;
import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.iphistory.model.HistoricalIP;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where the IPs players joined from are kept: Mongo or the backend API. Only read when staff ask, so servers don't
 * cache them and saving sends no packet.
 */
public interface IPHistoryStore extends BackendStore {

    CompletableFuture<List<HistoricalIP>> fetchAll(UUID playerUUID);

    /**
     * Adds a login to the player's entry for an IP, or creates the entry. Repeating the same login changes nothing.
     *
     * @param changed true if the player last joined from another IP
     * @return the entry with the login added
     */
    CompletableFuture<HistoricalIP> addLogin(UUID playerUUID, String ipAddress, long loginAt, boolean changed);

    /**
     * @return the other players who last joined from an IP
     */
    CompletableFuture<List<Alt>> fetchAlts(UUID playerUUID, String ipAddress);

}
