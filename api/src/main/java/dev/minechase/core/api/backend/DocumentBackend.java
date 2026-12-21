package dev.minechase.core.api.backend;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and writes one kind of id-keyed model (tags, kill tags, prefixes...) through the backend API
 * instead of Mongo. The backend saves first and then publishes the update/delete packet, so
 * implementations only report whether the call worked.
 */
public interface DocumentBackend<T> {

    CompletableFuture<List<T>> fetchAll();

    /**
     * @return the value, or null if the backend has none with that id
     */
    CompletableFuture<T> fetch(UUID id);

    CompletableFuture<Void> save(T value);

    CompletableFuture<Void> delete(UUID id);

}
