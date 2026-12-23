package dev.minechase.core.client.season;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.SeasonStore;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Reads and saves season data through the backend API. The backend saves to Mongo and sends the packets.
 */
public class ApiSeasonStore<T extends Documented> implements SeasonStore<T> {

    private final SeasonService service;
    private final String kind;
    private final Function<Document, T> parser;

    /**
     * @param kind the system's part of the URL, e.g. "season-vaults"
     */
    public ApiSeasonStore(BackendClient client, String kind, Function<Document, T> parser) {
        this.service = client.create(SeasonService.class);
        this.kind = kind;
        this.parser = parser;
    }

    @Override
    public String getSource() {
        return BackendClient.SOURCE;
    }

    @Override
    public boolean ownsData() {
        return false;
    }

    @Override
    public CompletableFuture<List<T>> fetchAll() {
        return this.find(null, null);
    }

    @Override
    public CompletableFuture<List<T>> fetchByOwner(UUID ownerUUID) {
        return this.find(ownerUUID.toString(), null);
    }

    @Override
    public CompletableFuture<T> fetchByKey(String key) {
        return this.find(null, key).thenApply(values -> values.isEmpty() ? null : values.getFirst());
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return this.service.save(this.kind, BackendJson.toJson(value.toDocument())).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(UUID ownerUUID, String key) {
        return this.service.delete(this.kind, ownerUUID == null ? null : ownerUUID.toString(), key).thenAccept(BackendException::check);
    }

    private CompletableFuture<List<T>> find(String owner, String key) {
        return this.service.find(this.kind, owner, key).thenApply(response ->
                BackendJson.parse(BackendException.check(response)).getList("values", Document.class).stream().map(this.parser).toList());
    }

}
