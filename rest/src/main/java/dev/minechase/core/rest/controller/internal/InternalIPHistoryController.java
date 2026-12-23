package dev.minechase.core.rest.controller.internal;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.IPHistoryStore;
import dev.minechase.core.api.iphistory.IPHistoryHandler;
import org.bson.Document;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * The IPs players joined from, and who shares them.
 */
@RestController
@RequestMapping("/api/internal/ip-history/{player}")
public class InternalIPHistoryController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String findAll(@PathVariable UUID player) {
        return toJson(store().fetchAll(player).join().stream().map(Documented::toDocument).toList());
    }

    /**
     * Repeating the same login changes nothing, so servers can safely try again.
     */
    @PostMapping(value = "/logins", produces = MediaType.APPLICATION_JSON_VALUE)
    public String addLogin(@PathVariable UUID player, @RequestParam String ip, @RequestParam long at, @RequestParam boolean changed) {
        return BackendJson.toJson(store().addLogin(player, ip, at, changed).join().toDocument());
    }

    /**
     * Only ids and names: the rest of a user's data isn't needed to show alts.
     */
    @GetMapping(value = "/alts", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findAlts(@PathVariable UUID player, @RequestParam String ip) {
        return toJson(store().fetchAlts(player, ip).join().stream()
                .map(alt -> new Document("uniqueId", alt.uniqueId().toString()).append("name", alt.name())).toList());
    }

    private static String toJson(List<Document> values) {
        return BackendJson.toJson(new Document("values", values));
    }

    private static IPHistoryStore store() {
        IPHistoryHandler handler = InternalApi.core().getIpHistoryHandler();

        if (!handler.isLoaded()) throw InternalApi.starting();

        return handler.getStore();
    }

}
