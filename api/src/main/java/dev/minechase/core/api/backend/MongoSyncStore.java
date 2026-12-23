package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOptions;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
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
public class MongoSyncStore<T extends Documented & SyncLink> implements SyncStore<T> {

    private static final int CODE_ATTEMPTS = 100;

    private final String linkCollection, codeCollection, accountField;
    private final Function<Document, T> parser;
    private final Function<T, Packet> updatePacket, deletePacket;

    /**
     * @param accountField the field of a saved link that holds the account's id
     */
    public MongoSyncStore(String linkCollection, String codeCollection, String accountField, Function<Document, T> parser,
                          Function<T, Packet> updatePacket, Function<T, Packet> deletePacket) {
        this.linkCollection = linkCollection;
        this.codeCollection = codeCollection;
        this.accountField = accountField;
        this.parser = parser;
        this.updatePacket = updatePacket;
        this.deletePacket = deletePacket;
    }

    @Override
    public String getSource() {
        return "Mongo";
    }

    @Override
    public void prepare() {
        this.collection(this.linkCollection).createIndex(new Document("playerUUID", 1));
        this.collection(this.linkCollection).createIndex(new Document(this.accountField, 1));
    }

    @Override
    public CompletableFuture<T> fetchByPlayer(UUID playerUUID) {
        return this.findLink(byPlayer(playerUUID));
    }

    @Override
    public CompletableFuture<T> fetchByAccount(String accountId) {
        return this.findLink(Filters.eq(this.accountField, accountId));
    }

    @Override
    public CompletableFuture<Void> save(T link) {
        return CompletableFuture.runAsync(() -> {
            this.collection(this.linkCollection).replaceOne(byPlayer(link.getPlayerUUID()), link.toDocument(), new ReplaceOptions().upsert(true));
            MongoPublisher.send(this.updatePacket.apply(link));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(T link) {
        return CompletableFuture.runAsync(() -> {
            this.collection(this.linkCollection).deleteOne(byPlayer(link.getPlayerUUID()));
            MongoPublisher.send(this.deletePacket.apply(link));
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
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection(this.codeCollection).find(Filters.eq("code", code)).first();

            return document == null ? null : new SyncCode(document);
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Boolean> deleteCode(SyncCode code) {
        return CompletableFuture.supplyAsync(() -> this.collection(this.codeCollection).deleteOne(
                Filters.and(Filters.eq("code", code.getCode()), byPlayer(code.getPlayerUUID()))
        ).getDeletedCount() > 0, CoreAPI.POOL);
    }

    private CompletableFuture<T> findLink(Bson filter) {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection(this.linkCollection).find(filter).first();

            return document == null ? null : this.parser.apply(document);
        }, CoreAPI.POOL);
    }

    private static Bson byPlayer(UUID playerUUID) {
        return Filters.eq("playerUUID", playerUUID.toString());
    }

    private MongoCollection<Document> collection(String name) {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(name);
    }

}
