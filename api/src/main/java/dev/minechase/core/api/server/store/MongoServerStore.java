package dev.minechase.core.api.server.store;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.MongoStore;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.packet.ServerDeletePacket;
import dev.minechase.core.api.server.packet.ServerUpdatePacket;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps server details in Mongo.
 */
public class MongoServerStore extends MongoStore implements ServerStore {

    private static final String QUEUE_PAUSED = "queuePaused";

    public MongoServerStore() {
        super("Servers");
    }

    @Override
    public void prepare() {
        this.collection().createIndex(new Document("name", 1));
    }

    @Override
    public CompletableFuture<List<CoreServer>> fetchAll() {
        // Older versions could add the same server twice. The copy that was started last is the right one, so it comes last.
        return CompletableFuture.supplyAsync(() -> this.collection().find().sort(Sorts.ascending("startedAt"))
                .map(CoreServer::new).into(new ArrayList<>()), CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> save(CoreServer server) {
        return CompletableFuture.runAsync(() -> {
            Document details = server.toDocument();
            details.remove("name"); // Set by the filter.
            details.remove(QUEUE_PAUSED);

            Document saved = this.collection().findOneAndUpdate(
                    byName(server.getName()),
                    new Document("$set", details).append("$setOnInsert", new Document(QUEUE_PAUSED, server.isQueuePaused())),
                    new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
            );

            // Removes copies left by older versions, see fetchAll.
            this.collection().deleteMany(Filters.and(byName(server.getName()), Filters.ne("_id", saved.get("_id"))));
            publish(new ServerUpdatePacket(new CoreServer(saved)));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> setQueuePaused(String serverName, boolean paused) {
        return CompletableFuture.runAsync(() -> {
            this.collection().updateMany(byName(serverName), Updates.set(QUEUE_PAUSED, paused));
            Document saved = this.collection().find(byName(serverName)).first();

            if (saved == null) throw new IllegalStateException("There is no server named " + serverName);

            publish(new ServerUpdatePacket(new CoreServer(saved)));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(CoreServer server) {
        return CompletableFuture.runAsync(() -> {
            this.collection().deleteMany(byName(server.getName()));
            publish(new ServerDeletePacket(server));
        }, CoreAPI.POOL);
    }

    private static Bson byName(String name) {
        return Filters.eq("name", name);
    }

}
