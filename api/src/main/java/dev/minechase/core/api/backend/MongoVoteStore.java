package dev.minechase.core.api.backend;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import dev.minechase.core.api.CoreAPI;

import java.util.concurrent.CompletableFuture;

public class MongoVoteStore implements VoteStore {

    @Override
    public CompletableFuture<Void> addVote(String address) {
        return CompletableFuture.runAsync(() -> CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("VoteStats")
                .updateOne(Filters.eq("address", address), Updates.inc("votes", 1), new UpdateOptions().upsert(true)), CoreAPI.POOL);
    }

}
