package dev.minechase.core.client.player;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.api.PlayerModel;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.player.PlayerDocumentStore;
import dev.minechase.core.client.ApiStore;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;
import retrofit2.Response;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Reads and saves per-player models through the backend API. The backend saves to Mongo and sends the packets.
 *
 * <pre>new ApiPlayerDocumentStore&lt;&gt;(client, "permissions", ScopedPermission::new)</pre>
 */
public class ApiPlayerDocumentStore<T extends Documented & PlayerModel> extends ApiStore<PlayerDocumentService> implements PlayerDocumentStore<T> {

    private final String kind;
    private final Function<Document, T> parser;

    /**
     * @param kind the system's part of the URL, e.g. "permissions"
     */
    public ApiPlayerDocumentStore(BackendClient client, String kind, Function<Document, T> parser) {
        super(client, PlayerDocumentService.class);
        this.kind = kind;
        this.parser = parser;
    }

    @Override
    public CompletableFuture<List<T>> fetchAll(UUID playerUUID) {
        return this.service.findByPlayer(this.kind, playerUUID.toString()).thenApply(this::parseList);
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return this.service.save(this.kind, value.getId().toString(), BackendJson.toJson(value.toDocument()))
                .thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> expire(T value) {
        return this.service.expire(this.kind, value.getId().toString(), BackendJson.toJson(value.toDocument()))
                .thenAccept(BackendException::check);
    }

    protected List<T> parseList(Response<String> response) {
        return parseList(response, this.parser);
    }

}
