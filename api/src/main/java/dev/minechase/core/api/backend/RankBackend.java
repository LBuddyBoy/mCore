package dev.minechase.core.api.backend;

import dev.minechase.core.api.rank.model.Rank;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Where ranks are read from and written to when a server does not talk to Mongo itself.
 * <p>
 * The backend saves the rank and then publishes the Redis packet, so implementations only
 * report whether the call worked. Caches are updated by the packet, like before.
 */
public interface RankBackend {

    CompletableFuture<List<Rank>> fetchAll();

    /**
     * @return the rank, or null if the backend has no rank with that id
     */
    CompletableFuture<Rank> fetch(UUID id);

    CompletableFuture<Void> save(Rank rank);

    CompletableFuture<Void> delete(UUID id);

}
