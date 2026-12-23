package dev.minechase.core.rest.controller.internal;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.season.SeasonHandler;
import org.bson.Document;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

/**
 * Routes for a system built on {@link SeasonHandler}, for game servers that use the backend instead of Mongo.
 * A subclass sets the URL and the handler.
 */
public abstract class InternalSeasonController<T extends Documented> {

    private final String label;

    /**
     * @param label what one value is called in error messages, e.g. "season vault"
     */
    protected InternalSeasonController(String label) {
        this.label = label;
    }

    protected abstract SeasonHandler<?, T> handler();

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String findAll() {
        return toJson(this.loadedHandler().getStore().fetchAll().join());
    }

    @GetMapping(params = "owner", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByOwner(@RequestParam UUID owner) {
        return toJson(this.loadedHandler().getStore().fetchByOwner(owner).join());
    }

    @GetMapping(params = "key", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByKey(@RequestParam String key) {
        T value = this.loadedHandler().getStore().fetchByKey(key).join();

        return toJson(value == null ? List.of() : List.of(value));
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> save(@RequestBody String body) {
        SeasonHandler<?, T> handler = this.loadedHandler();

        handler.pushUpdate(InternalApi.parse(body, this.label, handler::parse)).join();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@RequestParam(required = false) UUID owner, @RequestParam String key) {
        this.loadedHandler().getStore().delete(owner, key).join();
        return ResponseEntity.noContent().build();
    }

    private SeasonHandler<?, T> loadedHandler() {
        SeasonHandler<?, T> handler = this.handler();

        if (!handler.isLoaded()) throw InternalApi.starting();
        return handler;
    }

    private static String toJson(List<? extends Documented> values) {
        return BackendJson.toJson(new Document("values", values.stream().map(Documented::toDocument).toList()));
    }

}
