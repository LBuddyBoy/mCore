package dev.minechase.core.api.backend.document;

import com.mongodb.client.model.Filters;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IdentifiedModel;
import dev.minechase.core.api.backend.MongoStore;
import org.bson.Document;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Keeps models in a Mongo collection. Saves first, then sends the packet.
 */
public class MongoDocumentStore<T extends Documented & IdentifiedModel> extends MongoStore implements DocumentStore<T> {

    private final Function<Document, T> parser;
    private final Function<T, Packet> updatePacket, deletePacket;

    public MongoDocumentStore(String collectionName, Function<Document, T> parser, Function<T, Packet> updatePacket, Function<T, Packet> deletePacket) {
        super(collectionName);
        this.parser = parser;
        this.updatePacket = updatePacket;
        this.deletePacket = deletePacket;
    }

    @Override
    public CompletableFuture<List<T>> fetchAll() {
        return this.find(new Document(), this.parser);
    }

    @Override
    public CompletableFuture<T> fetch(UUID id) {
        return this.findFirst(Filters.eq("id", id.toString()), this.parser);
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return CompletableFuture.runAsync(() -> {
            upsert(this.collection(), Filters.eq("id", value.getId().toString()), value.toDocument());
            publish(this.updatePacket.apply(value));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(T value) {
        return CompletableFuture.runAsync(() -> {
            this.collection().deleteOne(Filters.eq("id", value.getId().toString()));
            publish(this.deletePacket.apply(value));
        }, CoreAPI.POOL);
    }

}
