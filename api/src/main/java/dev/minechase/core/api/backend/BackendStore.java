package dev.minechase.core.api.backend;

/**
 * Where one system's data is read from and saved to: Mongo or the backend API. Each system adds its own reads and saves.
 */
public interface BackendStore {

    /**
     * @return the store's name for logs, e.g. "Mongo"
     */
    String getSource();

    /**
     * @return true if this server owns the data, so it is the one to create defaults and indexes, and to clean up after deletes
     */
    boolean ownsData();

    /**
     * Called once at startup, before anything is loaded.
     */
    default void prepare() {
    }

}
