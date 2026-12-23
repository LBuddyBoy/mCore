package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReturnDocument;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.model.UserChanges;
import dev.minechase.core.api.user.packet.UserUpdatePacket;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps users in Mongo.
 */
public class MongoUserStore implements UserStore {

    private static final int ATTEMPTS = 50;

    @Override
    public String getSource() {
        return "Mongo";
    }

    @Override
    public void prepare() {
        this.collection().createIndex(new Document("uniqueId", -1), new IndexOptions().unique(true));
        this.collection().createIndex(new Document("name", -1));
        this.collection().createIndex(new Document("currentIpAddress", 1));
    }

    @Override
    public CompletableFuture<Document> load(UUID playerUUID, String name) {
        return CompletableFuture.supplyAsync(() -> this.findOrCreate(playerUUID, name), CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Document> save(UUID playerUUID, String name, UserChanges changes) {
        return CompletableFuture.supplyAsync(() -> {
            Document saved = this.apply(playerUUID, name, changes);

            MongoPublisher.send(new UserUpdatePacket(saved));
            return saved;
        }, CoreAPI.POOL);
    }

    private Document apply(UUID playerUUID, String name, UserChanges changes) {
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            Document current = this.findOrCreate(playerUUID, name);
            Long revision = current.getLong(UserChanges.REVISION_FIELD);
            Document update = changes.changedFields(current);

            // Always goes up, also if something else removed the last one.
            update.put(UserChanges.REVISION_FIELD, Math.max(revision == null ? 0 : revision + 1, System.currentTimeMillis()));

            // Only saves if nobody else saved since it was read, because the metadata is one field.
            Document saved = this.collection().findOneAndUpdate(
                    Filters.and(byId(playerUUID), Filters.eq(UserChanges.REVISION_FIELD, revision)),
                    new Document("$set", update),
                    new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER).projection(Projections.excludeId())
            );

            if (saved != null) return saved;
        }

        throw new IllegalStateException("User " + playerUUID + " kept changing while saving");
    }

    private Document findOrCreate(UUID playerUUID, String name) {
        Document document = this.collection().find(byId(playerUUID)).projection(Projections.excludeId()).first();

        if (document != null) return document;

        // Two servers may do this at once; only the first creates the user.
        return this.collection().findOneAndUpdate(
                byId(playerUUID),
                new Document("$setOnInsert", withoutId(new User(playerUUID, name).toDocument())),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER).projection(Projections.excludeId())
        );
    }

    /**
     * Mongo takes the id from the filter, and refuses to get it twice.
     */
    private static Document withoutId(Document user) {
        user.remove("uniqueId");
        return user;
    }

    private static Bson byId(UUID playerUUID) {
        return Filters.eq("uniqueId", playerUUID.toString());
    }

    private MongoCollection<Document> collection() {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Users");
    }

}
