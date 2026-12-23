package dev.minechase.core.client.vote;

import dev.minechase.core.api.vote.store.VoteStore;
import dev.minechase.core.client.ApiStore;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;

import java.util.concurrent.CompletableFuture;

/**
 * Counts votes through the backend API.
 */
public class ApiVoteStore extends ApiStore<VoteService> implements VoteStore {

    public ApiVoteStore(BackendClient client) {
        super(client, VoteService.class);
    }

    @Override
    public CompletableFuture<Void> addVote(String address) {
        return this.service.addVote(address).thenAccept(BackendException::check);
    }

}
