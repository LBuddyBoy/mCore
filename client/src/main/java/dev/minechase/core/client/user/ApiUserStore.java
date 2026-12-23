package dev.minechase.core.client.user;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.UserStore;
import dev.minechase.core.api.user.model.UserChanges;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;
import retrofit2.Response;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads and saves users through the backend API. The backend saves to Mongo and sends the packets.
 */
public class ApiUserStore implements UserStore {

    private final UserService service;

    public ApiUserStore(BackendClient client) {
        this.service = client.create(UserService.class);
    }

    @Override
    public String getSource() {
        return BackendClient.SOURCE;
    }

    @Override
    public CompletableFuture<Document> load(UUID playerUUID, String name) {
        return this.service.load(playerUUID.toString(), name).thenApply(ApiUserStore::parse);
    }

    @Override
    public CompletableFuture<Document> save(UUID playerUUID, String name, UserChanges changes) {
        return this.service.save(playerUUID.toString(), name, BackendJson.toJson(changes.toDocument())).thenApply(ApiUserStore::parse);
    }

    private static Document parse(Response<String> response) {
        return BackendJson.parse(BackendException.check(response));
    }

}
