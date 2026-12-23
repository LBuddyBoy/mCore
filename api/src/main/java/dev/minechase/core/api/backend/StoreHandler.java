package dev.minechase.core.api.backend;

import dev.lbuddyboy.commons.api.util.IModule;

/**
 * Parent of the handlers that read and save through one {@link BackendStore}.
 */
public abstract class StoreHandler<S extends BackendStore> implements IModule, StoreBacked<S> {

    protected final S store;
    private volatile boolean loaded;

    protected StoreHandler(S store) {
        this.store = store;
    }

    @Override
    public void load() {
        this.store.prepare();
        this.loadData();
        this.loaded = true;
    }

    /**
     * Loads what has to be in memory before the server runs. Throw to stop the server from running without it.
     */
    protected void loadData() {
    }

    @Override
    public void unload() {
    }

    @Override
    public S getStore() {
        return this.store;
    }

    @Override
    public boolean isLoaded() {
        return this.loaded;
    }

}
