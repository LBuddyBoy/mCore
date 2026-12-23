package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.iphistory.store.IPHistoryStore;
import org.bson.Document;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * The IPs players joined from, and who shares them.
 */
@RestController
@RequestMapping("/api/internal/ip-history/{player}")
public class InternalIPHistoryController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String findAll(@PathVariable UUID player) {
        return InternalApi.toJson(store().fetchAll(player).join());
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
        return InternalApi.listToJson(store().fetchAlts(player, ip).join().stream()
                .map(alt -> new Document("uniqueId", alt.uniqueId().toString()).append("name", alt.name())).toList());
    }

    private static IPHistoryStore store() {
        return InternalApi.loaded(InternalApi.core().getIpHistoryHandler()).getStore();
    }

}
