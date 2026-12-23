package dev.minechase.core.rest.controller.internal;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.sync.SyncHandler;
import dev.minechase.core.api.sync.model.SyncCode;
import dev.minechase.core.api.sync.model.SyncLink;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Links between players and their Discord or website accounts, and the codes used to make them.
 */
@RestController
@RequestMapping("/api/internal/sync/{service}")
public class InternalSyncController {

    @GetMapping(value = "/links", params = "player", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByPlayer(@PathVariable String service, @RequestParam UUID player) {
        // Read Mongo rather than the cache, so changes made there by hand show up.
        return toJson(handler(service).getStore().fetchByPlayer(player).join());
    }

    @GetMapping(value = "/links", params = "account", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByAccount(@PathVariable String service, @RequestParam String account) {
        return toJson(handler(service).getStore().fetchByAccount(account).join());
    }

    @PutMapping(value = "/links/{player}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> save(@PathVariable String service, @PathVariable UUID player, @RequestBody String body) {
        save(handler(service), player, body);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/links/{player}")
    public ResponseEntity<Void> delete(@PathVariable String service, @PathVariable UUID player) {
        delete(handler(service), player);
        return ResponseEntity.noContent().build();
    }

    /**
     * Answers with the player's unused code if they already have one.
     */
    @PostMapping(value = "/codes", produces = MediaType.APPLICATION_JSON_VALUE)
    public String createCode(@PathVariable String service, @RequestParam UUID player) {
        return BackendJson.toJson(handler(service).createCode(player).join().toDocument());
    }

    @GetMapping(value = "/codes", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findCode(@PathVariable String service, @RequestParam int code) {
        return toJson(handler(service).getSyncCode(code).join());
    }

    @DeleteMapping(value = "/codes/{code}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String deleteCode(@PathVariable String service, @PathVariable int code, @RequestParam UUID player) {
        return BackendJson.toJson(new Document("deleted", handler(service).getStore().deleteCode(new SyncCode(player, code)).join()));
    }

    private static <T extends Documented & SyncLink> void save(SyncHandler<T> handler, UUID player, String body) {
        T link = InternalApi.parse(body, "link", handler::parse);

        if (!player.equals(link.getPlayerUUID())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The player in the body doesn't match the URL.");
        }
        if (link.getAccountId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The link has no account.");
        }

        handler.pushLink(link).join();
    }

    private static <T extends Documented & SyncLink> void delete(SyncHandler<T> handler, UUID player) {
        T link = handler.getStore().fetchByPlayer(player).join();

        if (link == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "That player isn't synced.");

        handler.pushUnlink(link).join();
    }

    private static String toJson(Documented value) {
        return BackendJson.toJson(new Document("values", value == null ? List.of() : List.of(value.toDocument())));
    }

    private static SyncHandler<?> handler(String service) {
        SyncHandler<?> handler = switch (service) {
            case "discord" -> InternalApi.core().getDiscordSyncHandler();
            case "website" -> InternalApi.core().getWebsiteSyncHandler();
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no sync service with that name.");
        };

        if (!handler.isLoaded()) throw InternalApi.starting();
        return handler;
    }

}
