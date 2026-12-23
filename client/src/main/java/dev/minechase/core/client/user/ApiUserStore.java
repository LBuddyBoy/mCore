package dev.minechase.core.client.user;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.user.model.UserChanges;
import dev.minechase.core.api.user.store.UserStore;
import dev.minechase.core.client.ApiStore;
import dev.minechase.core.client.BackendClient;
import org.bson.Document;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads and saves users through the backend API. The backend saves to Mongo and sends the packets.
 */
public class ApiUserStore extends ApiStore<UserService> implements UserStore {

    public ApiUserStore(BackendClient client) {
        super(client, UserService.class);
    }

    @Override
    public CompletableFuture<Document> load(UUID playerUUID, String name) {
        return this.service.load(playerUUID.toString(), name).thenApply(ApiUserStore::parse);
    }

    @Override
    public CompletableFuture<Document> save(UUID playerUUID, String name, UserChanges changes) {
        return this.service.save(playerUUID.toString(), name, BackendJson.toJson(changes.toDocument())).thenApply(ApiUserStore::parse);
    }

}
