package dev.minechase.core.api.backend.document;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendStartup;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Keeps a handler's in-memory map in step with its {@link DocumentStore}.
 * <p>
 * Commands edit the cached object itself and then save the whole thing, so three things need care:
 * <ul>
 *     <li>Saves of the same value go out one at a time, in order, so an older copy can't land last.</li>
 *     <li>Every save sends a packet, which this server also gets for its own saves. While this server is editing a
 *     value, those packets may be older than the cached object, so the store is asked for its copy instead.</li>
 *     <li>If a save fails, the cached value goes back to the last copy the store is known to have.</li>
 * </ul>
 */
public final class BackedCache<T> {

    /**
     * How long after this server's last save a packet may still be a late one for an earlier save.
     */
    private static final long LATE_PACKET_NANOS = TimeUnit.SECONDS.toNanos(10);

    private final String label;
    private final DocumentStore<T> store;
    private final Map<UUID, T> cache;
    private final Function<T, UUID> idOf;
    private final UnaryOperator<T> copier;
    private final Consumer<UUID> onUpdate;

    /**
     * Separate copies of what the store last confirmed, untouched by edits to the cached objects.
     */
    private final Map<UUID, T> confirmed = new HashMap<>();
    private final Map<UUID, Writes> writes = new HashMap<>();

    /**
     * @param label  plural name for logs, e.g. "tags"
     * @param copier makes an independent copy of a value
     * @param onUpdate called with a value's id after a saved copy of it reached the cache, except by {@link #load()}
     */
    public BackedCache(String label, DocumentStore<T> store, Map<UUID, T> cache, Function<T, UUID> idOf, UnaryOperator<T> copier, Consumer<UUID> onUpdate) {
        this.label = label;
        this.store = store;
        this.cache = cache;
        this.idOf = idOf;
        this.copier = copier;
        this.onUpdate = onUpdate;
    }

    /**
     * Fills the cache from the store. Blocking; only call at startup.
     *
     * @throws IllegalStateException if the store can't be reached (see {@link BackendStartup}), so the server doesn't run with an empty cache
     */
    public void load() {
        List<T> loaded = BackendStartup.load(this.label, this.store.getSource(), this.store::fetchAll);

        synchronized (this) {
            loaded.forEach(this::apply);
        }

        CoreAPI.getInstance().info("Loaded " + loaded.size() + " " + this.label + " from " + this.store.getSource() + ".");
    }

    /**
     * Saves to the store, after any earlier saves of the same value.
     * If it fails, the cache goes back to the last confirmed copy. Saves already waiting behind it contain the same
     * failed edit, so they fail too.
     */
    public CompletableFuture<Void> save(T value) {
        UUID id = this.idOf.apply(value);
        T snapshot = this.copier.apply(value);
        CompletableFuture<Throwable> outcome;

        synchronized (this) {
            Writes state = this.begin(id);
            int failuresBefore = state.failures;

            this.cache.put(id, value);

            outcome = state.last.thenCompose(ignored -> {
                synchronized (this) {
                    if (state.failures != failuresBefore) return CompletableFuture.<Void>failedFuture(state.lastFailure);
                }

                return this.store.save(snapshot);
            }).handle((ignored, throwable) -> {
                synchronized (this) {
                    if (throwable == null) {
                        this.confirmed.put(id, snapshot);
                    } else if (state.failures == failuresBefore) {
                        state.failures++;
                        state.lastFailure = throwable;
                        this.restore(id);
                    }
                }

                this.finish(id, state, throwable != null);
                if (throwable == null) this.notifyUpdated(id);
                return throwable;
            });

            state.last = outcome;
        }

        return failIfPresent(outcome);
    }

    /**
     * Deletes from the store, after any earlier saves of the same value.
     */
    public CompletableFuture<Void> delete(T value) {
        UUID id = this.idOf.apply(value);
        CompletableFuture<Throwable> outcome;

        synchronized (this) {
            Writes state = this.begin(id);

            outcome = state.last.thenCompose(ignored -> this.store.delete(value)).handle((ignored, throwable) -> {
                if (throwable == null) {
                    synchronized (this) {
                        this.forget(id);
                    }
                }

                this.finish(id, state, throwable != null);
                return throwable;
            });

            state.last = outcome;
        }

        return failIfPresent(outcome);
    }

    /**
     * Handles an update packet.
     */
    public void receiveUpdate(T value) {
        UUID id = this.idOf.apply(value);

        if (this.receive(id, () -> this.apply(value))) this.notifyUpdated(id);
    }

    /**
     * Handles a delete packet.
     */
    public void receiveDelete(UUID id) {
        this.receive(id, () -> this.forget(id));
    }

    /**
     * @return true if the packet was applied, false if the store is asked for its copy instead
     */
    private boolean receive(UUID id, Runnable apply) {
        synchronized (this) {
            Writes state = this.writes.get(id);

            if (state == null || (state.pending == 0 && System.nanoTime() - state.finishedAt > LATE_PACKET_NANOS)) {
                apply.run();
                return true;
            }

            if (state.pending > 0) {
                state.refreshWhenDone = true;
                return false;
            }
        }

        this.refresh(id);
        return false;
    }

    /**
     * Replaces the cached copy with the store's copy (or drops it if the store has none),
     * unless this server starts another save before the answer arrives.
     */
    private void refresh(UUID id) {
        Writes state;
        int started, refresh;

        synchronized (this) {
            state = this.writes.computeIfAbsent(id, ignored -> new Writes());
            started = state.started;
            refresh = ++state.refreshes;
        }

        this.store.fetch(id).whenComplete((value, throwable) -> {
            if (throwable != null) {
                CoreAPI.getInstance().warning("Couldn't reload " + this.label + " entry " + id + " from " + this.store.getSource() + ": " + throwable.getMessage());
                return;
            }

            synchronized (this) {
                if (state.started != started || state.refreshes != refresh) return;

                if (value == null) {
                    this.forget(id);
                } else {
                    this.apply(value);
                }
            }

            if (value != null) this.notifyUpdated(id);
        });
    }

    /**
     * Never call while holding the lock. Doesn't throw, so a failing listener can't make a finished save look failed.
     */
    private void notifyUpdated(UUID id) {
        try {
            this.onUpdate.accept(id);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Writes begin(UUID id) {
        Writes state = this.writes.computeIfAbsent(id, ignored -> new Writes());

        state.started++;
        state.pending++;
        return state;
    }

    private void finish(UUID id, Writes state, boolean failed) {
        synchronized (this) {
            state.pending--;
            state.finishedAt = System.nanoTime();
            // A failed call may still have reached the store (e.g. a timeout), so check what it has.
            if (failed) state.refreshWhenDone = true;
            if (state.pending > 0 || !state.refreshWhenDone) return;

            state.refreshWhenDone = false;
        }

        this.refresh(id);
    }

    private void apply(T value) {
        UUID id = this.idOf.apply(value);

        this.cache.put(id, value);
        this.confirmed.put(id, this.copier.apply(value));
    }

    private void forget(UUID id) {
        this.cache.remove(id);
        this.confirmed.remove(id);
    }

    private void restore(UUID id) {
        T value = this.confirmed.get(id);

        if (value == null) {
            this.cache.remove(id);
        } else {
            this.cache.put(id, this.copier.apply(value));
        }
    }

    private static CompletableFuture<Void> failIfPresent(CompletableFuture<Throwable> outcome) {
        return outcome.thenCompose(throwable -> throwable == null
                ? CompletableFuture.completedFuture(null)
                : CompletableFuture.failedFuture(throwable));
    }

    /**
     * This server's saves and deletes of one value. Guarded by the cache's lock.
     */
    private static final class Writes {

        /**
         * Completes (never exceptionally) when the newest save or delete is done.
         */
        private CompletableFuture<Throwable> last = CompletableFuture.completedFuture(null);
        private Throwable lastFailure;
        private int pending, started, failures, refreshes;
        private long finishedAt = System.nanoTime();
        private boolean refreshWhenDone;

    }

}
