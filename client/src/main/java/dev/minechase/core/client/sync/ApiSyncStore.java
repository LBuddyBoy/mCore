package dev.minechase.core.client.sync;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.SyncStore;
import dev.minechase.core.api.sync.model.SyncCode;
import dev.minechase.core.api.sync.model.SyncLink;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;
import retrofit2.Response;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Reads and saves account links and sync codes through the backend API. The backend saves to Mongo and sends the packets.
 */
public class ApiSyncStore<T extends Documented & SyncLink> implements SyncStore<T> {

    private final SyncService service;
    private final String name;
    private final Function<Document, T> parser;

    /**
     * @param name "discord" or "website"
     */
    public ApiSyncStore(BackendClient client, String name, Function<Document, T> parser) {
        this.service = client.create(SyncService.class);
        this.name = name;
        this.parser = parser;
    }

    @Override
    public String getSource() {
        return BackendClient.SOURCE;
    }

    @Override
    public CompletableFuture<T> fetchByPlayer(UUID playerUUID) {
        return this.service.findByPlayer(this.name, playerUUID.toString()).thenApply(response -> first(response, this.parser));
    }

    @Override
    public CompletableFuture<T> fetchByAccount(String accountId) {
        return this.service.findByAccount(this.name, accountId).thenApply(response -> first(response, this.parser));
    }

    @Override
    public CompletableFuture<Void> save(T link) {
        return this.service.save(this.name, link.getPlayerUUID().toString(), BackendJson.toJson(link.toDocument())).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(T link) {
        return this.service.delete(this.name, link.getPlayerUUID().toString()).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<SyncCode> createCode(UUID playerUUID) {
        return this.service.createCode(this.name, playerUUID.toString()).thenApply(response -> new SyncCode(BackendJson.parse(BackendException.check(response))));
    }

    @Override
    public CompletableFuture<SyncCode> fetchCode(int code) {
        return this.service.findCode(this.name, code).thenApply(response -> first(response, SyncCode::new));
    }

    @Override
    public CompletableFuture<Boolean> deleteCode(SyncCode code) {
        return this.service.deleteCode(this.name, code.getCode(), code.getPlayerUUID().toString())
                .thenApply(response -> BackendJson.parse(BackendException.check(response)).getBoolean("deleted"));
    }

    private static <V> V first(Response<String> response, Function<Document, V> parser) {
        List<Document> values = BackendJson.parse(BackendException.check(response)).getList("values", Document.class);

        return values.isEmpty() ? null : parser.apply(values.getFirst());
    }

}
