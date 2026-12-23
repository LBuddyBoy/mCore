package dev.minechase.core.api.season;

import dev.lbuddyboy.commons.api.cache.AbstractMapCacheModule;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.StoreBacked;
import dev.minechase.core.api.season.store.SeasonStore;
import org.bson.Document;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * Season data by player. Sends everything Commons' cache module would read from or write to Mongo through a
 * {@link SeasonStore} instead, so its methods work the same with either store.
 *
 * @param <U> what tells one player's values apart
 */
public abstract class SeasonHandler<U, T extends Documented> extends AbstractMapCacheModule<UUID, U, T> implements StoreBacked<SeasonStore<T>> {

    private final SeasonStore<T> store;
    private volatile boolean loaded;

    protected SeasonHandler(Class<U> mapKeyClass, SeasonStore<T> store) {
        super(UUID.class, mapKeyClass);
        this.store = store;
    }

    @Override
    public void load() {
        if (this.store.ownsData()) {
            this.mongoClient = CoreAPI.getInstance().getMongoHandler().getClient();
            super.load();
        }

        this.loaded = true;
    }

    @Override
    public String getDatabaseName() {
        return CoreAPI.getInstance().getMongoHandler().getDatabaseName();
    }

    @Override
    public String getKFieldName() {
        return "ownerUUID";
    }

    @Override
    public SeasonStore<T> getStore() {
        return this.store;
    }

    @Override
    public boolean isLoaded() {
        return this.loaded;
    }

    public T parse(Document document) {
        return this.constructValue(document);
    }

    /**
     * Saves a value, then tells every server. If it can't be saved, the future fails and nothing changes.
     */
    public CompletableFuture<Void> pushUpdate(T value) {
        T snapshot = this.constructValue(value.toDocument());

        return this.store.save(snapshot).thenRun(() -> this.receiveUpdate(snapshot));
    }

    /**
     * Handles an update packet. Only updates this server's cache; use {@link #pushUpdate} to save.
     */
    public void receiveUpdate(T value) {
        Document document = value.toDocument();
        CompletableFuture<Map<U, T>> cached = this.cache.getIfPresent(this.constructKey(document));

        // Not needed on this server; it is read from the store when it is.
        if (cached == null) return;

        // Right away if it is loaded, unlike update(), so a menu opened after a save never shows the old value.
        cached.thenAccept(values -> values.put(this.constructMapKey(document), value));
    }

    @Override
    public CompletableFuture<? extends Map<U, T>> asyncLoad(UUID ownerUUID, Executor executor) {
        return this.store.fetchByOwner(ownerUUID).thenApply(values -> {
            Map<U, T> byKey = new ConcurrentHashMap<>();
            values.forEach(value -> byKey.put(this.constructMapKey(value.toDocument()), value));
            return byKey;
        });
    }

    @Override
    public CompletableFuture<List<T>> getAll() {
        return this.store.fetchAll();
    }

    @Override
    public CompletableFuture<T> getValue(U key, T defaultValue) {
        return this.store.fetchByKey(key.toString()).thenApply(value -> value == null ? defaultValue : value);
    }

    @Override
    public void save(T value, boolean async) {
        this.finish(this.store.save(value), async, "save");
    }

    @Override
    public void delete(UUID ownerUUID, U key, boolean async) {
        this.invalidate(ownerUUID, key);
        this.finish(this.store.delete(ownerUUID, key.toString()), async, "delete");
    }

    @Override
    public void delete(U key, boolean async) {
        this.finish(this.store.delete(null, key.toString()), async, "delete");
    }

    @Override
    public void delete(T value, boolean async) {
        Document document = value.toDocument();

        this.delete(this.constructKey(document), this.constructMapKey(document), async);
    }

    private void finish(CompletableFuture<Void> change, boolean async, String action) {
        if (!async) {
            change.join();
            return;
        }

        change.exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't " + action + " " + this.getCollectionName() + " data in " + this.store.getSource() + ": " + throwable);
            return null;
        });
    }

}
