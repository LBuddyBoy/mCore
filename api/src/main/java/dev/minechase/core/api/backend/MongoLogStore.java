package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * Keeps logs in Mongo.
 */
public class MongoLogStore implements LogStore {

    /**
     * Every field that can hold a player's UUID. All but actorUUID are JSON text.
     */
    private static final List<String> PLAYER_FIELDS = List.of("actorUUID", "punishment", "grant", "permission", "historicalIp");

    @Override
    public String getSource() {
        return "Mongo";
    }

    /**
     * Without these, saving a log and loading the newest logs both read the whole collection.
     */
    @Override
    public void prepare() {
        CompletableFuture.runAsync(() -> {
            this.collection().createIndex(new Document("id", 1));
            this.collection().createIndex(new Document("loggedAt", -1).append("id", -1));
        }, CoreAPI.POOL).exceptionally(throwable -> {
            CoreAPI.getInstance().warning("Couldn't create the indexes for logs: " + throwable);
            return null;
        });
    }

    @Override
    public CompletableFuture<List<CoreLog>> find(LogQuery query) {
        return CompletableFuture.supplyAsync(() -> {
            List<CoreLog> logs = new ArrayList<>();

            try (MongoCursor<Document> cursor = this.collection().find(toFilter(query)).sort(Sorts.descending("loggedAt", "id")).iterator()) {
                while (logs.size() < query.limit() && cursor.hasNext()) {
                    CoreLog log = CoreLog.fromDocument(cursor.next());

                    if (query.matches(log)) logs.add(log);
                }
            }

            return logs;
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> save(CoreLog log) {
        return CompletableFuture.runAsync(() -> this.collection().replaceOne(Filters.eq("id", log.getId().toString()), log.toDocument(), new ReplaceOptions().upsert(true)), CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> delete(UUID id) {
        return CompletableFuture.runAsync(() -> this.collection().deleteOne(Filters.eq("id", id.toString())), CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> deleteAll(CoreLogType type) {
        return CompletableFuture.runAsync(() -> this.collection().deleteMany(Filters.eq("type", type.name())), CoreAPI.POOL);
    }

    private static Bson toFilter(LogQuery query) {
        List<Bson> filters = new ArrayList<>();

        if (query.type() != null) filters.add(Filters.eq("type", query.type().name()));
        if (query.target() != null) filters.add(mentions(query.target()));
        if (query.sender() != null) filters.add(mentions(query.sender()));

        if (query.before() != null) {
            Bson older = Filters.lt("loggedAt", query.before());

            filters.add(query.beforeId() == null ? older : Filters.or(older, Filters.and(
                    Filters.eq("loggedAt", query.before()),
                    Filters.lt("id", query.beforeId().toString())
            )));
        }

        return filters.isEmpty() ? new Document() : Filters.and(filters);
    }

    /**
     * Skips logs that don't mention the player at all. {@link LogQuery#matches} then checks in which role.
     */
    private static Bson mentions(UUID player) {
        Pattern pattern = Pattern.compile(player.toString());

        return Filters.or(PLAYER_FIELDS.stream().map(field -> Filters.regex(field, pattern)).toList());
    }

    private MongoCollection<Document> collection() {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Logs");
    }

}
