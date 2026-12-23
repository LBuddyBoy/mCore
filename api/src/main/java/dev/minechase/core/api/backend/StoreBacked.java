package dev.minechase.core.api.backend;

/**
 * A handler that reads and saves through one {@link BackendStore}. Extend {@link StoreHandler} instead, unless the
 * handler already has another parent class.
 */
public interface StoreBacked<S extends BackendStore> {

    S getStore();

    /**
     * @return true once everything the handler needs at startup has been loaded
     */
    boolean isLoaded();

}
