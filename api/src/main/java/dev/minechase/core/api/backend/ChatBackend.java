package dev.minechase.core.api.backend;

import dev.minechase.core.api.chat.model.ChatSettings;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Chat filter and per-server chat settings (slow chat, chat mute) through the backend API.
 */
public interface ChatBackend {

    CompletableFuture<List<String>> fetchFilter();

    CompletableFuture<Void> saveFilter(List<String> filter);

    /**
     * The backend creates default settings for the server if it has none.
     */
    CompletableFuture<ChatSettings> fetchSettings(String serverName);

    CompletableFuture<Void> saveSettings(ChatSettings settings);

}
