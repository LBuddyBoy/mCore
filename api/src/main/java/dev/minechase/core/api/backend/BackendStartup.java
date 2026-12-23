package dev.minechase.core.api.backend;

import dev.minechase.core.api.CoreAPI;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/**
 * Loads data from Mongo or the backend API while a server starts. Waits out a backend that is starting or restarting,
 * instead of failing on the first dropped connection.
 */
public final class BackendStartup {

    private static final long GIVE_UP_AFTER_SECONDS = 60;
    private static final long ATTEMPT_TIMEOUT_SECONDS = 15;
    private static final long RETRY_DELAY_SECONDS = 2;

    private BackendStartup() {
    }

    /**
     * Blocking; only call at startup.
     *
     * @param what what is being loaded, for logs, e.g. "tags"
     * @param source where it is loaded from, for logs, e.g. "the backend API"
     * @throws IllegalStateException if the source refuses the request, or still can't answer after a minute,
     *                               so the server doesn't run without the data
     */
    public static <T> T load(String what, String source, Supplier<CompletableFuture<T>> request) {
        long giveUpAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(GIVE_UP_AFTER_SECONDS);

        while (true) {
            Throwable failure;

            try {
                return request.get().get(ATTEMPT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while loading " + what + " from " + source, e);
            } catch (Exception e) {
                failure = unwrap(e);
            }

            if (!isTemporary(failure)) {
                throw new IllegalStateException("Couldn't load " + what + " from " + source, failure);
            }

            if (System.nanoTime() + TimeUnit.SECONDS.toNanos(RETRY_DELAY_SECONDS) >= giveUpAt) {
                throw new IllegalStateException("Couldn't load " + what + " from " + source + " after trying for "
                        + GIVE_UP_AFTER_SECONDS + " seconds. Is it running?", failure);
            }

            CoreAPI.getInstance().warning("Couldn't load " + what + " from " + source + " yet, because it isn't answering. Trying again in "
                    + RETRY_DELAY_SECONDS + " seconds. (" + failure + ")");

            try {
                TimeUnit.SECONDS.sleep(RETRY_DELAY_SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while loading " + what + " from " + source, e);
            }
        }
    }

    /**
     * @return true if trying again later may work, e.g. because the backend is restarting
     */
    public static boolean isTemporary(Throwable throwable) {
        Throwable failure = unwrap(throwable);

        return failure instanceof IOException || failure instanceof TimeoutException
                || (failure instanceof TemporaryFailure temporary && temporary.isTemporary());
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable cause = throwable;

        while ((cause instanceof CompletionException || cause instanceof ExecutionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }

        return cause;
    }

}
