package dev.minechase.core.client.player;

import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.grant.store.GrantStore;
import dev.minechase.core.client.BackendClient;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and saves grants through the backend API.
 */
public class ApiGrantStore extends ApiPlayerDocumentStore<Grant> implements GrantStore {

    public ApiGrantStore(BackendClient client) {
        super(client, "grants", Grant::new);
    }

    @Override
    public CompletableFuture<List<Grant>> fetchByRank(UUID rankId) {
        return this.service.findGrantsByRank(rankId.toString()).thenApply(this::parseList);
    }

}
