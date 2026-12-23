package dev.minechase.core.api.log.store;

import dev.minechase.core.api.backend.BackendStore;
import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where logs are kept: Mongo or the backend API. Servers don't cache logs, so saving one sends no packet.
 */
public interface LogStore extends BackendStore {

    /**
     * @return the newest matching logs. Fewer than the query's limit means there are no more.
     */
    CompletableFuture<List<CoreLog>> find(LogQuery query);

    CompletableFuture<Void> save(CoreLog log);

    CompletableFuture<Void> delete(UUID id);

    CompletableFuture<Void> deleteAll(CoreLogType type);

}
