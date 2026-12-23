package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.iphistory.model.HistoricalIP;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps IP history in Mongo.
 */
public class MongoIPHistoryStore implements IPHistoryStore {

    @Override
    public String getSource() {
        return "Mongo";
    }

    @Override
    public void prepare() {
        this.collection("IPHistory").createIndex(new Document("playerUUID", 1));
        this.collection("IPHistory").createIndex(new Document("id", 1));
    }

    @Override
    public CompletableFuture<List<HistoricalIP>> fetchAll(UUID playerUUID) {
        return CompletableFuture.supplyAsync(() -> this.collection("IPHistory").find(Filters.eq("playerUUID", playerUUID.toString()))
                .map(HistoricalIP::new).into(new ArrayList<>()), CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<HistoricalIP> addLogin(UUID playerUUID, String ipAddress, long loginAt, boolean changed) {
        // One update instead of saving the whole entry, so logins on two servers at once are both kept.
        Bson update = Updates.combine(
                Updates.addToSet("logins", loginAt),
                changed ? Updates.set("lastChangedAt", loginAt) : Updates.setOnInsert("lastChangedAt", loginAt),
                Updates.setOnInsert("originalChangedAt", loginAt),
                Updates.setOnInsert("id", UUID.randomUUID().toString())
        );

        return CompletableFuture.supplyAsync(() -> new HistoricalIP(this.collection("IPHistory").findOneAndUpdate(
                Filters.and(Filters.eq("playerUUID", playerUUID.toString()), Filters.eq("ipAddress", ipAddress)),
                update,
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        )), CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<List<Alt>> fetchAlts(UUID playerUUID, String ipAddress) {
        return CompletableFuture.supplyAsync(() -> this.collection("Users")
                .find(Filters.and(Filters.eq("currentIpAddress", ipAddress), Filters.ne("uniqueId", playerUUID.toString())))
                .projection(Projections.include("uniqueId", "name"))
                .map(document -> new Alt(UUID.fromString(document.getString("uniqueId")), document.getString("name")))
                .into(new ArrayList<>()), CoreAPI.POOL);
    }

    private MongoCollection<Document> collection(String name) {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(name);
    }

}
