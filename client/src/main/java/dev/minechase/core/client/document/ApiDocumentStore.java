package dev.minechase.core.client.document;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.api.IdentifiedModel;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.DocumentStore;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Reads and saves models through the backend API. The backend saves to Mongo and sends the packets.
 *
 * <pre>new ApiDocumentStore&lt;&gt;(client, "tags", Tag::new)</pre>
 */
public class ApiDocumentStore<T extends Documented & IdentifiedModel> implements DocumentStore<T> {

    private final DocumentService service;
    private final String kind;
    private final Function<Document, T> parser;

    /**
     * @param kind the system's part of the URL, e.g. "kill-tags"
     */
    public ApiDocumentStore(BackendClient client, String kind, Function<Document, T> parser) {
        this.service = client.create(DocumentService.class);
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
        return this.service.findAll(this.kind).thenApply(response -> {
            Document document = BackendJson.parse(BackendException.check(response));

            return document.getList("values", Document.class).stream().map(this.parser).toList();
        });
    }

    @Override
    public CompletableFuture<T> fetch(UUID id) {
        return this.service.find(this.kind, id.toString()).thenApply(response -> {
            if (response.code() == 404) return null;

            return this.parser.apply(BackendJson.parse(BackendException.check(response)));
        });
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return this.service.save(this.kind, value.getId().toString(), BackendJson.toJson(value.toDocument()))
                .thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(T value) {
        return this.service.delete(this.kind, value.getId().toString()).thenAccept(BackendException::check);
    }

}
