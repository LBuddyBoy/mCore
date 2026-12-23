package dev.minechase.core.api.backend;

import dev.minechase.core.api.sync.model.SyncCode;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where the links between players and one other service (Discord or the website), and the codes used to make them,
 * are read from and saved to: Mongo or the backend API.
 */
public interface SyncStore<T> {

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
     * @return the player's link, or null if they have none. Fails if that can't be checked.
     */
    CompletableFuture<T> fetchByPlayer(UUID playerUUID);

    /**
     * @return the link of an account on the other service, or null if it has none. Fails if that can't be checked.
     */
    CompletableFuture<T> fetchByAccount(String accountId);

    /**
     * Saves a link and tells every server. Replaces the player's earlier link, if any.
     */
    CompletableFuture<Void> save(T link);

    /**
     * Deletes a link and tells every server.
     */
    CompletableFuture<Void> delete(T link);

    /**
     * @return the player's unused code, or a new one if they have none
     */
    CompletableFuture<SyncCode> createCode(UUID playerUUID);

    /**
     * @return the code, or null if it doesn't exist or was used
     */
    CompletableFuture<SyncCode> fetchCode(int code);

    /**
     * Uses up a code.
     *
     * @return false if it was already gone, e.g. because someone else used it a moment earlier
     */
    CompletableFuture<Boolean> deleteCode(SyncCode code);

}
