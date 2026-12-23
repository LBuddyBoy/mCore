package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A store that keeps its data in Mongo. Saves first, then sends the packets.
 */
public abstract class MongoStore implements BackendStore {

    private final String collectionName;

    /**
     * @param collectionName the store's main collection
     */
    protected MongoStore(String collectionName) {
        this.collectionName = collectionName;
    }

    @Override
    public final String getSource() {
        return "Mongo";
    }

    @Override
    public final boolean ownsData() {
        return true;
    }

    protected final MongoCollection<Document> collection() {
        return this.collection(this.collectionName);
    }

    protected final MongoCollection<Document> collection(String name) {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(name);
    }

    protected final <V> CompletableFuture<List<V>> find(Bson filter, Function<Document, V> parser) {
        return CompletableFuture.supplyAsync(() -> this.collection().find(filter).map(parser::apply).into(new ArrayList<>()), CoreAPI.POOL);
    }

    /**
     * @return the first match, or null if there is none
     */
    protected final <V> CompletableFuture<V> findFirst(Bson filter, Function<Document, V> parser) {
        return this.findFirst(this.collectionName, filter, parser);
    }

    protected final <V> CompletableFuture<V> findFirst(String collectionName, Bson filter, Function<Document, V> parser) {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection(collectionName).find(filter).first();

            return document == null ? null : parser.apply(document);
        }, CoreAPI.POOL);
    }

    /**
     * Replaces the matching document, or adds it if there is none. Blocking.
     */
    protected static void upsert(MongoCollection<Document> collection, Bson filter, Document document) {
        collection.replaceOne(filter, document, new ReplaceOptions().upsert(true));
    }

    /**
     * Sends a packet after a save. Doesn't throw if Redis is down: the data is already saved, so the save must not be
     * reported as failed.
     */
    protected static void publish(Packet packet) {
        try {
            packet.send();
        } catch (Exception e) {
            CoreAPI.getInstance().warning("Saved to Mongo, but couldn't send " + packet.getClass().getSimpleName() + " to the other servers: " + e);
        }
    }

}
