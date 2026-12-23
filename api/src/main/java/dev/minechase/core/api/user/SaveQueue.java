package dev.minechase.core.api.user;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Runs saves of one user after each other. Saves asked for while one is running are combined into one, which picks up
 * everything changed until it starts.
 */
public final class SaveQueue {

    private CompletableFuture<Void> last = CompletableFuture.completedFuture(null);
    private CompletableFuture<Void> waiting;

    /**
     * @return completes once everything changed before this call is saved
     */
    public CompletableFuture<Void> add(Supplier<CompletableFuture<Void>> save) {
        CompletableFuture<Void> previous, next = new CompletableFuture<>();

        synchronized (this) {
            if (this.waiting != null) return this.waiting;

            previous = this.last;
            this.waiting = next;
            this.last = next;
        }

        previous.whenComplete((ignored, throwable) -> {
            synchronized (this) {
                this.waiting = null;
            }

            try {
                save.get().whenComplete((saved, failure) -> {
                    if (failure != null) next.completeExceptionally(failure);
                    else next.complete(null);
                });
            } catch (Throwable failure) {
                next.completeExceptionally(failure);
            }
        });

        return next;
    }

}
