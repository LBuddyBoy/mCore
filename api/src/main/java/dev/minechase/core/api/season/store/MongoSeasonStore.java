package dev.minechase.core.api.season.store;

import com.mongodb.client.model.Filters;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.MongoStore;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Keeps season data in a Mongo collection. Saves first, then sends the packet.
 */
public class MongoSeasonStore<T extends Documented> extends MongoStore implements SeasonStore<T> {

    private static final String OWNER_FIELD = "ownerUUID";

    private final String keyField;
    private final Function<Document, T> parser;
    private final Function<T, Packet> updatePacket;

    /**
     * @param keyField the field that tells one player's values apart
     */
    public MongoSeasonStore(String collectionName, String keyField, Function<Document, T> parser, Function<T, Packet> updatePacket) {
        super(collectionName);
        this.keyField = keyField;
        this.parser = parser;
        this.updatePacket = updatePacket;
    }

    @Override
    public CompletableFuture<List<T>> fetchAll() {
        return this.find(new Document(), this.parser);
    }

    @Override
    public CompletableFuture<List<T>> fetchByOwner(UUID ownerUUID) {
        return this.find(Filters.eq(OWNER_FIELD, ownerUUID.toString()), this.parser);
    }

    @Override
    public CompletableFuture<T> fetchByKey(String key) {
        return this.findFirst(Filters.eq(this.keyField, key), this.parser);
    }

    @Override
    public CompletableFuture<Void> save(T value) {
        return CompletableFuture.runAsync(() -> {
            Document document = value.toDocument();

            upsert(this.collection(), this.filter(document.getString(OWNER_FIELD), document.getString(this.keyField)), document);
            publish(this.updatePacket.apply(value));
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

}
