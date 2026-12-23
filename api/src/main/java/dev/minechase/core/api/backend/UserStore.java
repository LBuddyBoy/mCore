package dev.minechase.core.api.backend;

import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.model.UserChanges;
import org.bson.Document;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where users are kept: Mongo or the backend API. Works with documents, because the servers that already have the
 * player in memory only take over what changed.
 */
public interface UserStore {

    /**
     * @return the store's name for logs, e.g. "Mongo"
     */
    String getSource();

    /**
     * Called once at startup.
     */
    default void prepare() {

    }

    /**
     * @param name only used to create the user if they don't exist yet
     */
    CompletableFuture<Document> load(UUID playerUUID, String name);

    /**
     * Makes the changes to the saved user, leaves everything else as it is, and then tells every server. Safe to repeat.
     *
     * @return the user as saved
     * @see User#getUnsavedChanges()
     */
    CompletableFuture<Document> save(UUID playerUUID, String name, UserChanges changes);

}
