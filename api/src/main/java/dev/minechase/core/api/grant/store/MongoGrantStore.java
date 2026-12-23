package dev.minechase.core.api.grant.store;

import com.mongodb.client.model.Filters;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.backend.player.MongoPlayerDocumentStore;
import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.grant.packet.GrantRemovePacket;
import dev.minechase.core.api.grant.packet.GrantUpdatePacket;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps grants in Mongo.
 */
public class MongoGrantStore extends MongoPlayerDocumentStore<Grant> implements GrantStore {

    public MongoGrantStore() {
        super("Grants", Grant::new, MongoGrantStore::packets);
    }

    @Override
    public CompletableFuture<List<Grant>> fetchByRank(UUID rankId) {
        return this.find(Filters.and(
                Filters.eq("rankId", rankId.toString()),
                Filters.eq("removedAt", Long.MAX_VALUE)
        ));
    }

    private static List<Packet> packets(Grant grant) {
        return grant.isRemoved()
                ? List.of(new GrantUpdatePacket(grant), new GrantRemovePacket(grant))
                : List.of(new GrantUpdatePacket(grant));
    }

}
