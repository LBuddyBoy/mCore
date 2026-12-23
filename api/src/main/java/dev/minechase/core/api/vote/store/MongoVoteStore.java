package dev.minechase.core.api.vote.store;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.MongoStore;

import java.util.concurrent.CompletableFuture;

public class MongoVoteStore extends MongoStore implements VoteStore {

    public MongoVoteStore() {
        super("VoteStats");
    }

    @Override
    public CompletableFuture<Void> addVote(String address) {
        return CompletableFuture.runAsync(() -> this.collection().updateOne(Filters.eq("address", address), Updates.inc("votes", 1), new UpdateOptions().upsert(true)), CoreAPI.POOL);
    }

}
