package dev.minechase.core.client.log;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.LogStore;
import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and saves logs through the backend API.
 */
public class ApiLogStore implements LogStore {

    private final LogService service;

    public ApiLogStore(BackendClient client) {
        this.service = client.create(LogService.class);
    }

    @Override
    public String getSource() {
        return BackendClient.SOURCE;
    }

    @Override
    public CompletableFuture<List<CoreLog>> find(LogQuery query) {
        return this.service.find(
                toString(query.target()), toString(query.sender()), query.server(),
                query.type() == null ? null : query.type().name(),
                query.before(), toString(query.beforeId()), query.limit()
        ).thenApply(response -> BackendJson.parse(BackendException.check(response))
                .getList("values", Document.class).stream().map(CoreLog::fromDocument).toList());
    }

    @Override
    public CompletableFuture<Void> save(CoreLog log) {
        return this.service.save(log.getId().toString(), BackendJson.toJson(log.toDocument())).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(UUID id) {
        return this.service.delete(id.toString()).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> deleteAll(CoreLogType type) {
        return this.service.deleteAll(type.name()).thenAccept(BackendException::check);
    }

    private static String toString(UUID id) {
        return id == null ? null : id.toString();
    }

}
