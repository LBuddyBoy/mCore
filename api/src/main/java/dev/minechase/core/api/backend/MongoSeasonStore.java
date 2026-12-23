package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Keeps season data in a Mongo collection. Saves first, then sends the packet.
 */
public class MongoSeasonStore<T extends Documented> implements SeasonStore<T> {

    private static final String OWNER_FIELD = "ownerUUID";

    private final String collectionName, keyField;
    private final Function<Document, T> parser;
    private final Function<T, Packet> updatePacket;

    /**
     * @param keyField the field that tells one player's values apart
     */
    public MongoSeasonStore(String collectionName, String keyField, Function<Document, T> parser, Function<T, Packet> updatePacket) {
        this.collectionName = collectionName;
        this.keyField = keyField;
        this.parser = parser;
        this.updatePacket = updatePacket;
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
        return this.find(new Document());
    }

    @Override
    public CompletableFuture<List<T>> fetchByOwner(UUID ownerUUID) {
        return this.find(Filters.eq(OWNER_FIELD, ownerUUID.toString()));
    }

    @Override
    public CompletableFuture<T> fetchByKey(String key) {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection().find(Filters.eq(this.keyField, key)).first();

            return document == null ? null : this.parser.apply(document);
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return CompletableFuture.runAsync(() -> {
            Document document = value.toDocument();

            this.collection().replaceOne(this.filter(document.getString(OWNER_FIELD), document.getString(this.keyField)), document, new ReplaceOptions().upsert(true));
            MongoPublisher.send(this.updatePacket.apply(value));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(UUID ownerUUID, String key) {
        return CompletableFuture.runAsync(() -> this.collection().deleteOne(this.filter(ownerUUID == null ? null : ownerUUID.toString(), key)), CoreAPI.POOL);
    }

    private Bson filter(String owner, String key) {
        Bson byKey = Filters.eq(this.keyField, key);

        return owner == null ? byKey : Filters.and(Filters.eq(OWNER_FIELD, owner), byKey);
    }

    private CompletableFuture<List<T>> find(Bson filter) {
        return CompletableFuture.supplyAsync(() -> this.collection().find(filter).map(this.parser::apply).into(new ArrayList<>()), CoreAPI.POOL);
    }

    private MongoCollection<Document> collection() {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(this.collectionName);
    }

}
