package dev.minechase.core.api.backend;

import dev.minechase.core.api.CoreAPI;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Repeats background saves nobody is waiting for while the store can't be reached, e.g. because the backend restarts.
 */
public final class BackendRetry {

    private static final int ATTEMPTS = 6;
    private static final long FIRST_DELAY_SECONDS = 5;

    private BackendRetry() {
    }

    /**
     * Tries for a few minutes, waiting longer each time.
     *
     * @param request must be safe to repeat: a failed attempt may still have reached the store
     * @return fails with the last error, or right away if trying again can't help
     */
    public static <T> CompletableFuture<T> run(Supplier<CompletableFuture<T>> request) {
        CompletableFuture<T> result = new CompletableFuture<>();

        attempt(request, result, 1);
        return result;
    }

    private static <T> void attempt(Supplier<CompletableFuture<T>> request, CompletableFuture<T> result, int attempt) {
        request.get().whenComplete((value, throwable) -> {
            if (throwable == null) {
                result.complete(value);
            } else if (attempt < ATTEMPTS && BackendStartup.isTemporary(throwable)) {
                CompletableFuture.delayedExecutor(FIRST_DELAY_SECONDS << (attempt - 1), TimeUnit.SECONDS, CoreAPI.POOL)
                        .execute(() -> attempt(request, result, attempt + 1));
            } else {
                result.completeExceptionally(throwable);
            }
        });
    }

}
