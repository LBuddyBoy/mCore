package dev.minechase.core.api.backend;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.chat.model.ChatSettings;
import dev.minechase.core.api.chat.packet.FilterUpdatePacket;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps the chat filter and chat settings in Mongo.
 */
public class MongoChatStore implements ChatStore {

    @Override
    public String getSource() {
        return "Mongo";
    }

    @Override
    public CompletableFuture<List<String>> fetchFilter() {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection("Filter").find(Filters.eq("settings", true)).first();

            if (document != null) return new ArrayList<>(document.getList("filter", String.class, new ArrayList<>()));

            List<String> defaults = new ArrayList<>(Arrays.asList(
                    "nigger",
                    "nigga",
                    "faggot",
                    "bean",
                    "beaner",
                    "gook",
                    "chink"
            ));

            this.writeFilter(defaults);
            return defaults;
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> saveFilter(List<String> filter) {
        return CompletableFuture.runAsync(() -> {
            this.writeFilter(filter);
            MongoPublisher.send(new FilterUpdatePacket(filter));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<ChatSettings> fetchSettings(String serverName) {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection("Chat").find(Filters.eq("serverName", serverName)).first();

            if (document != null) return new ChatSettings(document);

            ChatSettings settings = new ChatSettings(serverName);

            this.writeSettings(settings);
            return settings;
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<Void> saveSettings(ChatSettings settings) {
        return CompletableFuture.runAsync(() -> this.writeSettings(settings), CoreAPI.POOL);
    }

    private void writeFilter(List<String> filter) {
        Document document = new Document("settings", true).append("filter", filter);

        this.collection("Filter").replaceOne(Filters.eq("settings", true), document, new ReplaceOptions().upsert(true));
    }

    private void writeSettings(ChatSettings settings) {
        this.collection("Chat").replaceOne(Filters.eq("serverName", settings.getServerName()), settings.toDocument(), new ReplaceOptions().upsert(true));
    }

    private MongoCollection<Document> collection(String name) {
        return CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection(name);
    }

}
