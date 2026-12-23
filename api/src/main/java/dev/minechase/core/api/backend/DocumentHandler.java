package dev.minechase.core.api.backend;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.api.ScopedModel;
import lombok.AccessLevel;
import lombok.Getter;
import org.bson.Document;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Handler for a small set of models that every server keeps in memory: ranks, tags, kill tags and prefixes.
 * <p>
 * {@link DocumentStore} decides where they are saved. Everything else works the same with either store:
 * the store saves, then a packet goes out, and packets only update caches.
 */
@Getter
public abstract class DocumentHandler<T extends Documented & ScopedModel> implements IModule {

    private final DocumentStore<T> store;
    /**
     * True once everything has been loaded.
     */
    private volatile boolean loaded;

    @Getter(AccessLevel.PROTECTED)
    private final Map<UUID, T> values = new ConcurrentHashMap<>();
    @Getter(AccessLevel.NONE)
    private final BackedCache<T> cache;
    @Getter(AccessLevel.NONE)
    private final Function<Document, T> parser;

    /**
     * @param label plural name for logs, e.g. "tags"
     */
    protected DocumentHandler(String label, DocumentStore<T> store, Function<Document, T> parser) {
        this.store = store;
        this.parser = parser;
        this.cache = new BackedCache<>(label, store, this.values, T::getId, value -> parser.apply(value.toDocument()), this::onUpdated);
    }

    @Override
    public void load() {
        // Throws if the data can't be loaded, so the server doesn't run without it.
        this.cache.load();
        this.loaded = true;
    }

    @Override
    public void unload() {

    }

    public T parse(Document document) {
        return this.parser.apply(document);
    }

    /**
     * Saves a new or changed value and tells every server. The change shows on this server right away.
     * If it can't be saved, the future fails and this server goes back to the last saved copy.
     */
    public CompletableFuture<Void> pushUpdate(T value) {
        return this.cache.save(value);
    }

    /**
     * Deletes a value everywhere. If it can't be deleted, the future fails and nothing changes.
     */
    public CompletableFuture<Void> pushDelete(T value) {
        return this.cache.delete(value);
    }

    /**
     * Handles an update packet. Only updates this server's cache; use {@link #pushUpdate} to save.
     */
    public void receiveUpdate(T value) {
        this.cache.receiveUpdate(value);
    }

    /**
     * Handles a delete packet. Only updates this server's cache; use {@link #pushDelete} to delete.
     */
    public void receiveDelete(T value) {
        this.cache.receiveDelete(value.getId());
    }

    /**
     * Called after a saved value reached this server's cache, whichever server changed it. Not called while loading.
     */
    protected void onUpdated(UUID id) {

    }

    protected T findByName(String name) {
        return this.values.values().stream().filter(value -> value.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    protected T findLocalByName(String name) {
        return this.values.values().stream().filter(IScoped::isValidLocal).filter(value -> value.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    protected Map<UUID, T> findLocal() {
        return this.values.values().stream().filter(IScoped::isValidLocal).collect(Collectors.toMap(ScopedModel::getId, value -> value));
    }

}
