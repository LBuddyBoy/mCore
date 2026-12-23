package dev.minechase.core.api.backend;

import dev.minechase.core.api.chat.model.ChatSettings;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Where the chat filter and each server's chat settings (slow chat, chat mute) are kept: Mongo or the backend API.
 */
public interface ChatStore {

    /**
     * @return the store's name for logs, e.g. "Mongo"
     */
    String getSource();

    /**
     * Saves the default words first if there is no filter yet.
     */
    CompletableFuture<List<String>> fetchFilter();

    /**
     * Saves the filter, then tells every server.
     */
    CompletableFuture<Void> saveFilter(List<String> filter);

    /**
     * Saves default settings first if the server has none yet.
     */
    CompletableFuture<ChatSettings> fetchSettings(String serverName);

    CompletableFuture<Void> saveSettings(ChatSettings settings);

}
