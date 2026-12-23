package dev.minechase.core.api.backend.player;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.PlayerModel;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Keeps lists of per-player models in memory while they are used, by player or by something else such as an IP.
 */
public final class PlayerModelCache<K, T extends PlayerModel> {

    private final AsyncLoadingCache<K, List<T>> lists;

    public PlayerModelCache(Function<K, CompletableFuture<List<T>>> loader) {
        // A failed load isn't cached, so the next lookup tries again.
        this.lists = Caffeine.newBuilder()
                .expireAfterAccess(10, TimeUnit.MINUTES)
                .refreshAfterWrite(5, TimeUnit.MINUTES)
                .executor(CoreAPI.POOL)
                .buildAsync((key, executor) -> loader.apply(key).thenApply(List::copyOf));
    }

    public CompletableFuture<List<T>> get(K key) {
        return this.lists.get(key);
    }

    public boolean contains(K key) {
        return this.lists.getIfPresent(key) != null;
    }

    /**
     * Adds a value to its list, or replaces the older copy of it.
     *
     * @return the new list, or null if that list isn't in memory
     */
    public CompletableFuture<List<T>> update(K key, T value) {
        return this.lists.asMap().computeIfPresent(key, (ignored, current) -> current.thenApply(values -> merge(values, value)));
    }

    private static <T extends PlayerModel> List<T> merge(List<T> values, T value) {
        T current = values.stream().filter(other -> other.getId().equals(value.getId())).findFirst().orElse(null);

        // Nothing is ever given back after it was removed, so this is a late packet.
        if (current != null && current.isRemoved() && !value.isRemoved()) return values;

        List<T> merged = new ArrayList<>(values);

        merged.remove(current);
        merged.add(value);
        return List.copyOf(merged);
    }

}
