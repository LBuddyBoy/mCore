package dev.minechase.core.api.backend;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where one kind of model (ranks, tags...) is read from and saved to: Mongo or the backend API.
 * <p>
 * A save or delete finishes once the data is stored and the packet telling every server about it is on its way.
 */
public interface DocumentStore<T> {

    /**
     * @return the store's name for logs, e.g. "Mongo"
     */
    String getSource();

    /**
     * @return true if this server owns the data, so it is the one to create defaults and clean up after deletes
     */
    boolean ownsData();

    CompletableFuture<List<T>> fetchAll();

    /**
     * @return the value, or null if there is none with that id
     */
    CompletableFuture<T> fetch(UUID id);

    CompletableFuture<Void> save(T value);

    CompletableFuture<Void> delete(T value);

}
