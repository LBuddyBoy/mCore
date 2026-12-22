package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.ICoreAPI;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.chat.ChatHandler;
import dev.minechase.core.api.chat.model.ChatSettings;
import dev.minechase.core.api.chat.packet.FilterUpdatePacket;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/**
 * Chat filter (shared by every server) and chat settings (slow chat / chat mute, one per server).
 */
@RestController
@RequestMapping(value = "/api/internal/chat", produces = MediaType.APPLICATION_JSON_VALUE)
public class InternalChatController {

    @GetMapping("/filter")
    public String findFilter() {
        // Read Mongo rather than the cache: no command edits the filter, so changes are made there by hand.
        ChatHandler chat = chat();
        List<String> filter = chat.readFilter();

        chat.updateFilter(filter);

        return BackendJson.toJson(new Document("filter", filter));
    }

    @PutMapping(value = "/filter", consumes = MediaType.APPLICATION_JSON_VALUE)
    public synchronized String saveFilter(@RequestBody String body) {
        List<String> filter;

        try {
            filter = new ArrayList<>(BackendJson.parse(body).getList("filter", String.class));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body must be {\"filter\": [...]}.");
        }

        ChatHandler chat = chat();

        chat.saveFilter(filter);
        chat.updateFilter(filter);
        new FilterUpdatePacket(filter, null).send();

        return BackendJson.toJson(new Document("filter", filter));
    }

    @GetMapping("/settings/{server}")
    public String findSettings(@PathVariable String server) {
        // Creates and saves default settings when the server has none yet.
        return BackendJson.toJson(chat().getSettings(server).toDocument());
    }

    @PutMapping(value = "/settings/{server}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public String saveSettings(@PathVariable String server, @RequestBody String body) {
        ChatSettings settings;

        try {
            settings = new ChatSettings(BackendJson.parse(body));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body is not valid chat settings: " + e.getMessage());
        }

        if (!server.equalsIgnoreCase(settings.getServerName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Server name in the body doesn't match the URL.");
        }

        chat().saveSettings(settings);

        return BackendJson.toJson(settings.toDocument());
    }

    private static ChatHandler chat() {
        ICoreAPI core = InternalDocumentSetController.core();

        if (core.getChatHandler().getChatCollection() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mCore is still starting.");
        }

        return core.getChatHandler();
    }

}
