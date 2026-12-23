package dev.minechase.core.api.log;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendStartup;
import dev.minechase.core.api.backend.LogStore;
import dev.minechase.core.api.backend.MongoLogStore;
import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import lombok.Getter;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Getter
public class LogHandler implements IModule {

    private static final int SAVE_ATTEMPTS = 6;
    private static final long FIRST_RETRY_SECONDS = 5;

    private final LogStore store;
    private volatile boolean loaded;

    public LogHandler() {
        this(new MongoLogStore());
    }

    public LogHandler(LogStore store) {
        this.store = store;
    }

    @Override
    public void load() {
        this.store.prepare();
        this.loaded = true;
    }

    @Override
    public void unload() {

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
        this.saveLog(log, 1);
    }

    private void saveLog(CoreLog log, int attempt) {
        this.store.save(log).whenComplete((ignored, throwable) -> {
            if (throwable == null) return;

            if (attempt < SAVE_ATTEMPTS && BackendStartup.isTemporary(throwable)) {
                CompletableFuture.delayedExecutor(FIRST_RETRY_SECONDS << (attempt - 1), TimeUnit.SECONDS, CoreAPI.POOL)
                        .execute(() -> this.saveLog(log, attempt + 1));
                return;
            }

            CoreAPI.getInstance().warning("Couldn't save a log to " + this.store.getSource() + ", so it is lost: " + log.getAction() + " (" + throwable + ")");
        });
    }

}
