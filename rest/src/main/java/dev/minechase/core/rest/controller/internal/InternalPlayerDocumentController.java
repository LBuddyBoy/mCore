package dev.minechase.core.rest.controller.internal;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.api.PlayerModel;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.PlayerDocumentHandler;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Routes for a system built on {@link PlayerDocumentHandler}, for game servers that use the backend instead of Mongo.
 * A subclass sets the URL and the handler.
 * <p>
 * The handler does the saving and sends the packets. Bodies are {@link BackendJson} strings. Nothing is ever deleted:
 * removing a value is a save, so the player's history stays complete.
 */
public abstract class InternalPlayerDocumentController<T extends Documented & PlayerModel> {

    private final String label;

    /**
     * @param label what one value is called in error messages, e.g. "grant"
     */
    protected InternalPlayerDocumentController(String label) {
        this.label = label;
    }

    protected abstract PlayerDocumentHandler<T, ?> handler();

    @GetMapping(params = "player", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByPlayer(@RequestParam UUID player) {
        // Read Mongo rather than the cache, so changes made there by hand show up.
        return toJson(this.loadedHandler().getStore().fetchAll(player).join());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> save(@PathVariable UUID id, @RequestBody String body) {
        this.loadedHandler().pushUpdate(this.parse(id, body)).join();

        return ResponseEntity.noContent().build();
    }

    /**
     * Servers call this when they notice a value has run out. Only the first call changes anything.
     */
    @PostMapping(value = "/{id}/expire", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> expire(@PathVariable UUID id, @RequestBody String body) {
        T value = this.parse(id, body);

        if (!value.isRemoved()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The " + this.label + " isn't marked as removed.");
        }

        this.loadedHandler().pushExpire(value).join();

        return ResponseEntity.noContent().build();
    }

    protected PlayerDocumentHandler<T, ?> loadedHandler() {
        PlayerDocumentHandler<T, ?> handler = this.handler();

        if (!handler.isLoaded()) throw InternalApi.starting();

        return handler;
    }

    protected static String toJson(List<? extends Documented> values) {
        return BackendJson.toJson(new Document("values", values.stream().map(Documented::toDocument).toList()));
    }

    private T parse(UUID id, String body) {
        T value = InternalApi.parse(body, this.label, this.loadedHandler()::parse);

        if (!id.equals(value.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The " + this.label + " id in the body doesn't match the URL.");
        }

        if (value.getTargetUUID() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The " + this.label + " has no player.");
        }

        return value;
    }

}
