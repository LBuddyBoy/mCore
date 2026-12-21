package dev.minechase.core.client.chat;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.ChatBackend;
import dev.minechase.core.api.chat.model.ChatSettings;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ApiChatBackend implements ChatBackend {

    private final ChatService service;

    public ApiChatBackend(BackendClient client) {
        this.service = client.create(ChatService.class);
    }

    @Override
    public CompletableFuture<List<String>> fetchFilter() {
        return this.service.findFilter().thenApply(response -> new ArrayList<>(
                BackendJson.parse(BackendException.check(response)).getList("filter", String.class, new ArrayList<>())
        ));
    }

    @Override
    public CompletableFuture<Void> saveFilter(List<String> filter) {
        return this.service.saveFilter(BackendJson.toJson(new Document("filter", filter))).thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<ChatSettings> fetchSettings(String serverName) {
        return this.service.findSettings(serverName)
                .thenApply(response -> new ChatSettings(BackendJson.parse(BackendException.check(response))));
    }

    @Override
    public CompletableFuture<Void> saveSettings(ChatSettings settings) {
        return this.service.saveSettings(settings.getServerName(), BackendJson.toJson(settings.toDocument()))
                .thenAccept(BackendException::check);
    }

}
