package dev.minechase.core.client.vote;

import dev.minechase.core.api.backend.VoteStore;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;

import java.util.concurrent.CompletableFuture;

/**
 * Counts votes through the backend API.
 */
public class ApiVoteStore implements VoteStore {

    private final VoteService service;

    public ApiVoteStore(BackendClient client) {
        this.service = client.create(VoteService.class);
    }

    @Override
    public CompletableFuture<Void> addVote(String address) {
        return this.service.addVote(address).thenAccept(BackendException::check);
    }

}
