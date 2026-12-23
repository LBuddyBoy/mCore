package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IdentifiedModel;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Keeps models in a Mongo collection. Saves first, then sends the packet.
 */
public class MongoDocumentStore<T extends Documented & IdentifiedModel> implements DocumentStore<T> {

    private final String collectionName;
    private final Function<Document, T> parser;
    private final Function<T, Packet> updatePacket, deletePacket;

    public MongoDocumentStore(String collectionName, Function<Document, T> parser, Function<T, Packet> updatePacket, Function<T, Packet> deletePacket) {
        this.collectionName = collectionName;
        this.parser = parser;
        this.updatePacket = updatePacket;
        this.deletePacket = deletePacket;
    }

    @Override
    public String getSource() {
        return "Mongo";
    }

    @Override
    public boolean ownsData() {
        return true;
    }

    @Override
    public CompletableFuture<List<T>> fetchAll() {
        return CompletableFuture.supplyAsync(() -> {
            List<T> values = new ArrayList<>();

            for (Document document : this.collection().find()) {
                values.add(this.parser.apply(document));
            }

            return values;
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<T> fetch(UUID id) {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection().find(Filters.eq("id", id.toString())).first();

            return document == null ? null : this.parser.apply(document);
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return CompletableFuture.runAsync(() -> {
            this.collection().replaceOne(Filters.eq("id", value.getId().toString()), value.toDocument(), new ReplaceOptions().upsert(true));
            MongoPublisher.send(this.updatePacket.apply(value));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(T value) {
        return CompletableFuture.runAsync(() -> {
            this.collection().deleteOne(Filters.eq("id", value.getId().toString()));
            MongoPublisher.send(this.deletePacket.apply(value));
        }, CoreAPI.POOL);
    }

    private MongoCollection<Document> collection() {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(this.collectionName);
    }

}
