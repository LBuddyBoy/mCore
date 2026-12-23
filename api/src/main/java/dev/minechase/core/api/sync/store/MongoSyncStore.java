package dev.minechase.core.api.sync.store;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.MongoStore;
import dev.minechase.core.api.sync.model.SyncCode;
import dev.minechase.core.api.sync.model.SyncLink;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * Keeps links and codes in Mongo collections. Saves first, then sends the packet.
 */
public class MongoSyncStore<T extends Documented & SyncLink> extends MongoStore implements SyncStore<T> {

    private static final int CODE_ATTEMPTS = 100;

    private final String codeCollection, accountField;
    private final Function<Document, T> parser;
    private final Function<T, Packet> updatePacket, deletePacket;

    /**
     * @param accountField the field of a saved link that holds the account's id
     */
    public MongoSyncStore(String linkCollection, String codeCollection, String accountField, Function<Document, T> parser,
                          Function<T, Packet> updatePacket, Function<T, Packet> deletePacket) {
        super(linkCollection);
        this.codeCollection = codeCollection;
        this.accountField = accountField;
        this.parser = parser;
        this.updatePacket = updatePacket;
        this.deletePacket = deletePacket;
    }

    @Override
    public void prepare() {
        this.collection().createIndex(new Document("playerUUID", 1));
        this.collection().createIndex(new Document(this.accountField, 1));
    }

    @Override
    public CompletableFuture<T> fetchByPlayer(UUID playerUUID) {
        return this.findFirst(byPlayer(playerUUID), this.parser);
    }

    @Override
    public CompletableFuture<T> fetchByAccount(String accountId) {
        return this.findFirst(Filters.eq(this.accountField, accountId), this.parser);
    }

    @Override
    public CompletableFuture<Void> save(T link) {
        return CompletableFuture.runAsync(() -> {
            upsert(this.collection(), byPlayer(link.getPlayerUUID()), link.toDocument());
            publish(this.updatePacket.apply(link));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(T link) {
        return CompletableFuture.runAsync(() -> {
            this.collection().deleteOne(byPlayer(link.getPlayerUUID()));
            publish(this.deletePacket.apply(link));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<SyncCode> createCode(UUID playerUUID) {
        return CompletableFuture.supplyAsync(() -> {
            MongoCollection<Document> codes = this.collection(this.codeCollection);
            Document existing = codes.find(byPlayer(playerUUID)).first();

            if (existing != null) return new SyncCode(existing);

            for (int attempt = 0; attempt < CODE_ATTEMPTS; attempt++) {
                SyncCode code = new SyncCode(playerUUID, ThreadLocalRandom.current().nextInt(10_000, 100_000));
                Document fields = code.toDocument();
                fields.remove("code"); // Set by the filter.

                // Only inserts, so another player's code is never replaced.
                boolean created = codes.updateOne(Filters.eq("code", code.getCode()), new Document("$setOnInsert", fields),
                        new UpdateOptions().upsert(true)).getUpsertedId() != null;

                if (created) return code;
            }

            throw new IllegalStateException("Couldn't find an unused sync code in " + this.codeCollection);
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<SyncCode> fetchCode(int code) {
        return this.findFirst(this.codeCollection, Filters.eq("code", code), SyncCode::new);
    }

    @Override
    public CompletableFuture<Boolean> deleteCode(SyncCode code) {
        return CompletableFuture.supplyAsync(() -> this.collection(this.codeCollection).deleteOne(
                Filters.and(Filters.eq("code", code.getCode()), byPlayer(code.getPlayerUUID()))
        ).getDeletedCount() > 0, CoreAPI.POOL);
    }

    private static Bson byPlayer(UUID playerUUID) {
        return Filters.eq("playerUUID", playerUUID.toString());
    }

}
