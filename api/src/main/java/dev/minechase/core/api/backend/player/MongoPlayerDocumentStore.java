package dev.minechase.core.api.backend.player;

import com.mongodb.client.model.Filters;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.PlayerModel;
import dev.minechase.core.api.backend.MongoStore;
import dev.minechase.core.api.util.ExpiryClaim;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Keeps per-player models in a Mongo collection. Saves first, then sends the packets.
 */
public class MongoPlayerDocumentStore<T extends Documented & PlayerModel> extends MongoStore implements PlayerDocumentStore<T> {

    private final Function<Document, T> parser;
    private final Function<T, List<Packet>> packets;

    /**
     * @param packets the packets to send after a value was saved, in order
     */
    public MongoPlayerDocumentStore(String collectionName, Function<Document, T> parser, Function<T, List<Packet>> packets) {
        super(collectionName);
        this.parser = parser;
        this.packets = packets;
    }

    @Override
    public void prepare() {
        this.collection().createIndex(new Document("targetUUID", 1));
        this.collection().createIndex(new Document("id", 1));
    }

    @Override
    public CompletableFuture<List<T>> fetchAll(UUID playerUUID) {
        return this.find(Filters.eq("targetUUID", playerUUID.toString()));
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return CompletableFuture.runAsync(() -> {
            upsert(this.collection(), Filters.eq("id", value.getId().toString()), value.toDocument());
            this.publishAll(value);
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> expire(T value) {
        return CompletableFuture.runAsync(() -> {
            if (ExpiryClaim.claim(this.collection(), value)) this.publishAll(value);
        }, CoreAPI.POOL);
    }

    protected CompletableFuture<List<T>> find(Bson filter) {
        return this.find(filter, this.parser);
    }

    private void publishAll(T value) {
        this.packets.apply(value).forEach(MongoStore::publish);
    }

}
