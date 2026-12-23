package dev.minechase.core.api.backend.player;

import dev.minechase.core.api.backend.BackendStore;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where one kind of per-player model (grants, permissions, punishments) is read from and saved to: Mongo or the backend API.
 * <p>
 * A save finishes once the data is stored and the packets telling every server about it are on their way.
 */
public interface PlayerDocumentStore<T> extends BackendStore {

    /**
     * @return everything the player was ever given, including what has run out or was removed
     */
    CompletableFuture<List<T>> fetchAll(UUID playerUUID);

    CompletableFuture<Void> save(T value);

    /**
     * Saves that a value has run out, unless it was already removed. Every server notices for itself, so only the first
     * call for a value changes anything and sends packets.
     *
     * @param value already marked as removed
     */
    CompletableFuture<Void> expire(T value);

}
