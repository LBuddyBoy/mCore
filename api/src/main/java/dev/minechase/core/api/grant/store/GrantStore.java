package dev.minechase.core.api.grant.store;

import dev.minechase.core.api.backend.player.PlayerDocumentStore;
import dev.minechase.core.api.grant.model.Grant;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface GrantStore extends PlayerDocumentStore<Grant> {

    /**
     * @return every player's grants of a rank, without the removed ones
     */
    CompletableFuture<List<Grant>> fetchByRank(UUID rankId);

}
