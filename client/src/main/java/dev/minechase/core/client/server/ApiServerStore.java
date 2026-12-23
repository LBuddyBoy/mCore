package dev.minechase.core.client.server;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.store.ServerStore;
import dev.minechase.core.client.ApiStore;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and saves server details through the backend API. The backend saves to Mongo and sends the packets.
 */
public class ApiServerStore extends ApiStore<ServerService> implements ServerStore {

    public ApiServerStore(BackendClient client) {
        super(client, ServerService.class);
    }

    @Override
    public CompletableFuture<List<CoreServer>> fetchAll() {
        return this.service.findAll().thenApply(response -> parseList(response, CoreServer::new));
    }

    @Override
    public CompletableFuture<Void> save(CoreServer server) {
        return this.service.save(server.getName(), BackendJson.toJson(server.toDocument())).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> setQueuePaused(String serverName, boolean paused) {
        return this.service.setQueuePaused(serverName, paused).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(CoreServer server) {
        return this.service.delete(server.getName()).thenAccept(BackendException::check);
    }

}
