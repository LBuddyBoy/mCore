package dev.minechase.core.client.document;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.DocumentBackend;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * {@link DocumentBackend} for any model that turns itself into a Mongo document.
 *
 * <pre>new ApiDocumentBackend&lt;&gt;(client, "tags", Tag::new, Tag::getId)</pre>
 */
public class ApiDocumentBackend<T extends Documented> implements DocumentBackend<T> {

    public static final String TAGS = "tags";
    public static final String KILL_TAGS = "kill-tags";
    public static final String PREFIXES = "prefixes";

    private final DocumentSetService service;
    private final String kind;
    private final Function<Document, T> parser;
    private final Function<T, UUID> idOf;

    public ApiDocumentBackend(BackendClient client, String kind, Function<Document, T> parser, Function<T, UUID> idOf) {
        this.service = client.create(DocumentSetService.class);
        this.kind = kind;
        this.parser = parser;
        this.idOf = idOf;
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
        return this.service.save(this.kind, this.idOf.apply(value).toString(), BackendJson.toJson(value.toDocument()))
                .thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(UUID id) {
        return this.service.delete(this.kind, id.toString()).thenAccept(BackendException::check);
    }

}
