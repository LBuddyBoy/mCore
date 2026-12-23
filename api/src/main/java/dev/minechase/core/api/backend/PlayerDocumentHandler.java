package dev.minechase.core.api.backend;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.PlayerModel;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Handler for models that belong to one player: grants and permissions. Loaded when a player is looked up, and kept
 * in memory for as long as they are used.
 * <p>
 * {@link PlayerDocumentStore} decides where they are saved. Everything else works the same with either store:
 * the store saves, then a packet goes out, and packets only update caches.
 */
public abstract class PlayerDocumentHandler<T extends Documented & PlayerModel, S extends PlayerDocumentStore<T>> implements IModule {

    private final String label;
    private final S store;
    private final Function<Document, T> parser;
    private final AsyncLoadingCache<UUID, List<T>> cache;
    private volatile boolean loaded;

    /**
     * @param label plural name for logs, e.g. "grants"
     */
    protected PlayerDocumentHandler(String label, S store, Function<Document, T> parser) {
        this.label = label;
        this.store = store;
        this.parser = parser;
        // A failed load isn't cached, so the next lookup tries again.
        this.cache = Caffeine.newBuilder()
                .expireAfterAccess(10, TimeUnit.MINUTES)
                .refreshAfterWrite(5, TimeUnit.MINUTES)
                .executor(CoreAPI.POOL)
                .buildAsync((playerUUID, executor) -> store.fetchAll(playerUUID).thenApply(List::copyOf));
    }

    @Override
    public void load() {
        this.store.prepare();
        this.loaded = true;
    }

    @Override
    public void unload() {

    }

    public S getStore() {
        return this.store;
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public T parse(Document document) {
        return this.parser.apply(document);
    }

    /**
     * Saves a new or changed value, then tells every server. If it can't be saved, the future fails and nothing changes.
     */
    public CompletableFuture<Void> pushUpdate(T value) {
        T snapshot = this.copy(value);

        return this.store.save(snapshot).thenRun(() -> this.receiveUpdate(snapshot));
    }

    /**
     * Removes a value from its player. If that can't be saved, the future fails and the player keeps it.
     *
     * @param removedBy null for the console
     * @return the removed copy. The value passed in isn't changed.
     */
    public CompletableFuture<T> pushRemove(T value, UUID removedBy, String reason) {
        T removed = this.copy(value);

        removed.remove(removedBy, reason);
        return this.pushUpdate(removed).thenApply(ignored -> removed);
    }

    /**
     * Saves that a value has run out, see {@link PlayerDocumentStore#expire}.
     */
    public CompletableFuture<Void> pushExpire(T value) {
        return this.store.expire(value).thenRun(() -> this.onUpdated(value.getTargetUUID()));
    }

    /**
     * Handles an update packet. Only updates this server's cache; use {@link #pushUpdate} to save.
     */
    public void receiveUpdate(T value) {
        UUID playerUUID = value.getTargetUUID();

        if (this.cache.getIfPresent(playerUUID) == null) {
            // Not needed on this server; it is read from the store when it is.
            if (CoreAPI.getInstance().getUserHandler().getUser(playerUUID) == null) return;

            this.cache.get(playerUUID);
        }

        CompletableFuture<List<T>> updated = this.cache.asMap().computeIfPresent(playerUUID, (ignored, current) -> current.thenApply(values -> merge(values, value)));

        if (updated == null) return;

        updated.whenCompleteAsync((ignored, throwable) -> {
            if (throwable != null) {
                CoreAPI.getInstance().warning("Couldn't load the " + this.label + " of " + playerUUID + " from " + this.store.getSource() + ": " + throwable);
                return;
            }

            this.onUpdated(playerUUID);
        }, CoreAPI.POOL);
    }

    /**
     * @return everything the player was ever given, with what has run out marked as removed
     */
    protected CompletableFuture<List<T>> find(UUID playerUUID) {
        return this.cache.get(playerUUID).thenApplyAsync(values -> {
            values.forEach(this::checkExpiry);
            return values;
        });
    }

    /**
     * Called after a change to one of the player's values reached this server's cache, whichever server made it.
     */
    protected abstract void onUpdated(UUID playerUUID);

    private void checkExpiry(T value) {
        if (value.isRemoved() || !value.isExpired()) return;

        value.remove(null, "Expired");

        this.pushExpire(value).exceptionally(throwable -> {
            // It no longer counts either way. The next time it is loaded, this is tried again.
            CoreAPI.getInstance().warning("Couldn't save to " + this.store.getSource() + " that one of the " + this.label + " of " + value.getTargetUUID() + " expired: " + throwable);
            return null;
        });
    }

    private T copy(T value) {
        return this.parser.apply(value.toDocument());
    }

    private static <T extends PlayerModel> List<T> merge(List<T> values, T value) {
        List<T> merged = new ArrayList<>(values);
        T current = values.stream().filter(other -> other.getId().equals(value.getId())).findFirst().orElse(null);

        // Nothing is ever given back after it was removed, so this is a late packet.
        if (current != null && current.isRemoved() && !value.isRemoved()) return values;

        merged.remove(current);
        merged.add(value);
        return List.copyOf(merged);
    }

}
