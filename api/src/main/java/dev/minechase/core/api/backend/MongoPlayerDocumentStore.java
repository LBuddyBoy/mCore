package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.PlayerModel;
import dev.minechase.core.api.util.ExpiryClaim;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Keeps per-player models in a Mongo collection. Saves first, then sends the packets.
 */
public class MongoPlayerDocumentStore<T extends Documented & PlayerModel> implements PlayerDocumentStore<T> {

    private final String collectionName;
    private final Function<Document, T> parser;
    private final Function<T, List<Packet>> packets;

    /**
     * @param packets the packets to send after a value was saved, in order
     */
    public MongoPlayerDocumentStore(String collectionName, Function<Document, T> parser, Function<T, List<Packet>> packets) {
        this.collectionName = collectionName;
        this.parser = parser;
        this.packets = packets;
    }

    @Override
    public String getSource() {
        return "Mongo";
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
            this.collection().replaceOne(Filters.eq("id", value.getId().toString()), value.toDocument(), new ReplaceOptions().upsert(true));
            this.publish(value);
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> expire(T value) {
        return CompletableFuture.runAsync(() -> {
            if (ExpiryClaim.claim(this.collection(), value)) this.publish(value);
        }, CoreAPI.POOL);
    }

    protected CompletableFuture<List<T>> find(Bson filter) {
        return CompletableFuture.supplyAsync(() -> this.collection().find(filter).map(this.parser::apply).into(new ArrayList<>()), CoreAPI.POOL);
    }

    private void publish(T value) {
        this.packets.apply(value).forEach(MongoPublisher::send);
    }

    protected MongoCollection<Document> collection() {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(this.collectionName);
    }

}
