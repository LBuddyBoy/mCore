package dev.minechase.core.api.server.store;

import dev.minechase.core.api.backend.BackendStore;
import dev.minechase.core.api.server.model.CoreServer;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Where the details of servers that rarely change are kept: Mongo or the backend API. What changes all the time, such
 * as who is online, isn't saved here; see {@link dev.minechase.core.api.server.model.ServerHeartbeat}.
 */
public interface ServerStore extends BackendStore {

    CompletableFuture<List<CoreServer>> fetchAll();

    /**
     * Saves a server's own details, or adds the server, then tells every server. Leaves an existing server's queue
     * paused or running, because that can be changed from other servers at the same moment.
     */
    CompletableFuture<Void> save(CoreServer server);

    /**
     * Pauses or resumes a server's queue, then tells every server.
     */
    CompletableFuture<Void> setQueuePaused(String serverName, boolean paused);

    /**
     * Deletes a server, then tells every server.
     */
    CompletableFuture<Void> delete(CoreServer server);

}
