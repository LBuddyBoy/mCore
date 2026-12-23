package dev.minechase.core.api.chat.store;

import com.mongodb.client.model.Filters;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.MongoStore;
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
public class MongoChatStore extends MongoStore implements ChatStore {

    public MongoChatStore() {
        super("Chat");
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
            publish(new FilterUpdatePacket(filter));
        }, CoreAPI.POOL);
    }

    @Override
    public CompletableFuture<ChatSettings> fetchSettings(String serverName) {
        return CompletableFuture.supplyAsync(() -> {
            Document document = this.collection().find(Filters.eq("serverName", serverName)).first();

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

        upsert(this.collection("Filter"), Filters.eq("settings", true), document);
    }

    private void writeSettings(ChatSettings settings) {
        upsert(this.collection(), Filters.eq("serverName", settings.getServerName()), settings.toDocument());
    }

}
