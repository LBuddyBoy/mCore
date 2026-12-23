package dev.minechase.core.api.log;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendRetry;
import dev.minechase.core.api.backend.StoreHandler;
import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import dev.minechase.core.api.log.store.LogStore;
import dev.minechase.core.api.log.store.MongoLogStore;
import lombok.Getter;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Getter
public class LogHandler extends StoreHandler<LogStore> {

    public LogHandler() {
        this(new MongoLogStore());
    }

    public LogHandler(LogStore store) {
        super(store);
    }

    /**
     * @return the newest matching logs. Fewer than the query's limit means there are no more.
     */
    public CompletableFuture<List<CoreLog>> findLogs(LogQuery query) {
        return this.store.find(query);
    }

    public CompletableFuture<Void> deleteLog(CoreLog log) {
        return this.store.delete(log.getId());
    }

    public CompletableFuture<Void> deleteLogs(CoreLogType type) {
        return this.store.deleteAll(type);
    }

    /**
     * Saves in the background. Keeps trying for a few minutes if the store can't be reached, e.g. while the backend restarts.
     */
    public void saveLog(CoreLog log) {
        BackendRetry.run(() -> this.store.save(log)).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't save a log to " + this.store.getSource() + ", so it is lost: " + log.getAction() + " (" + throwable + ")");
            return null;
        });
    }

}
