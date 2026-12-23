package dev.minechase.core.api.backend;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where season vaults or season wrapped are read from and saved to: Mongo or the backend API.
 * Each value belongs to a player and has a key: the server for a vault, the id for a wrapped.
 */
public interface SeasonStore<T> {

    /**
     * @return the store's name for logs, e.g. "Mongo"
     */
    String getSource();

    /**
     * @return true if this server owns the data, so it is the one to create the indexes
     */
    boolean ownsData();

    CompletableFuture<List<T>> fetchAll();

    CompletableFuture<List<T>> fetchByOwner(UUID ownerUUID);

    /**
     * @return the first value with that key, or null if there is none
     */
    CompletableFuture<T> fetchByKey(String key);

    /**
     * Finishes once the data is stored and the packet telling every server about it is on its way.
     */
    CompletableFuture<Void> save(T value);

    /**
     * @param ownerUUID null for whichever player has that key
     */
    CompletableFuture<Void> delete(UUID ownerUUID, String key);

}
