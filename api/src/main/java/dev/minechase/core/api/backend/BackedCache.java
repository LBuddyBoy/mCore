package dev.minechase.core.api.backend;

import dev.minechase.core.api.CoreAPI;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Keeps a handler's in-memory map in step with the backend API.
 * <p>
 * The cache itself is still updated by Redis packets, which the backend publishes after saving.
 * This class only does the loading at startup and applies a successful write locally right away.
 */
public final class BackedCache<T> {

    /**
     * How long startup waits for the backend.
     */
    public static final long LOAD_TIMEOUT_SECONDS = 15;

    private final String label;
    private final DocumentBackend<T> backend;
    private final Map<UUID, T> cache;
    private final Function<T, UUID> idOf;

    /**
     * @param label plural name for logs, e.g. "tags"
     */
    public BackedCache(String label, DocumentBackend<T> backend, Map<UUID, T> cache, Function<T, UUID> idOf) {
        this.label = label;
        this.backend = backend;
        this.cache = cache;
        this.idOf = idOf;
    }

    /**
     * Fills the cache from the backend. Blocking; only call at startup.
     *
     * @throws IllegalStateException if the backend can't be reached, so the plugin doesn't run with an empty cache
     */
    public void load() {
        List<T> loaded;

        try {
            loaded = this.backend.fetchAll().get(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException("Couldn't load " + this.label + " from the backend API", e);
        }

        loaded.forEach(value -> this.cache.put(this.idOf.apply(value), value));
        CoreAPI.getInstance().info("Loaded " + loaded.size() + " " + this.label + " from the backend API.");
    }

    /**
     * Saves through the backend. On failure, reloads the value so an unsaved edit doesn't stay in the cache.
     */
    public CompletableFuture<Void> save(T value) {
        UUID id = this.idOf.apply(value);

        return this.backend.save(value)
                .thenRun(() -> this.cache.put(id, value))
                .whenComplete((ignored, throwable) -> {
                    if (throwable != null) this.refresh(id);
                });
    }

    public CompletableFuture<Void> delete(T value) {
        UUID id = this.idOf.apply(value);

        return this.backend.delete(id).thenRun(() -> this.cache.remove(id));
    }

    /**
     * Replaces the cached copy with the backend's copy (or drops it if the backend has none).
     */
    public CompletableFuture<Void> refresh(UUID id) {
        return this.backend.fetch(id).thenAccept(value -> {
            if (value == null) {
                this.cache.remove(id);
                return;
            }

            this.cache.put(id, value);
        }).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't reload " + this.label + " entry " + id + " from the backend API: " + throwable.getMessage());
            return null;
        });
    }

}
