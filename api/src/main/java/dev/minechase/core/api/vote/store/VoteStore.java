package dev.minechase.core.api.vote.store;

import dev.minechase.core.api.backend.BackendStore;

import java.util.concurrent.CompletableFuture;

/**
 * Where votes per IP address are counted: Mongo or the backend API.
 */
public interface VoteStore extends BackendStore {

    /**
     * Adds one vote. Don't repeat a failed call: the vote may have been counted anyway.
     */
    CompletableFuture<Void> addVote(String address);

}
