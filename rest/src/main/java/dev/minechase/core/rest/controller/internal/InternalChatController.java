package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.chat.ChatHandler;
import dev.minechase.core.api.chat.model.ChatSettings;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chat filter (shared by every server) and chat settings (slow chat / chat mute, one per server).
 */
@RestController
@RequestMapping(value = "/api/internal/chat", produces = MediaType.APPLICATION_JSON_VALUE)
public class InternalChatController {

    @GetMapping("/filter")
    public String findFilter() {
        // Read Mongo rather than the cache: the filter may have been edited there by hand.
        ChatHandler chat = chat();
        List<String> filter = chat.getStore().fetchFilter().join();

        chat.updateFilter(filter);

        return BackendJson.toJson(new Document("filter", filter));
    }

    @PutMapping(value = "/filter", consumes = MediaType.APPLICATION_JSON_VALUE)
    public synchronized String saveFilter(@RequestBody String body) {
        List<String> filter = InternalApi.parse(body, "filter",
                document -> new ArrayList<>(Objects.requireNonNull(document.getList("filter", String.class), "\"filter\" is missing")));

        chat().pushFilter(filter).join();

        return BackendJson.toJson(new Document("filter", filter));
    }

    @GetMapping("/settings/{server}")
    public String findSettings(@PathVariable String server) {
        // Creates and saves default settings when the server has none yet.
        return BackendJson.toJson(chat().getStore().fetchSettings(server).join().toDocument());
    }

    @PutMapping(value = "/settings/{server}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public String saveSettings(@PathVariable String server, @RequestBody String body) {
        ChatSettings settings = InternalApi.parse(body, "chat settings", ChatSettings::new);

        if (!server.equalsIgnoreCase(settings.getServerName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Server name in the body doesn't match the URL.");
        }

        chat().getStore().saveSettings(settings).join();

        return BackendJson.toJson(settings.toDocument());
    }

    private static ChatHandler chat() {
        ChatHandler chat = InternalApi.core().getChatHandler();

        if (!chat.isLoaded()) throw InternalApi.starting();

        return chat;
    }

}
