package dev.minechase.core.rest.controller.internal;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.api.IdentifiedModel;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.DocumentHandler;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Routes for a system built on {@link DocumentHandler}, for game servers that use the backend instead of Mongo.
 * A subclass sets the URL and the handler, and can refuse changes with {@link #checkSave} and {@link #checkDelete}.
 * <p>
 * The handler does the saving and sends the packets. Bodies are {@link BackendJson} strings.
 */
public abstract class InternalCrudController<T extends Documented & IdentifiedModel> {

    private final String label;

    /**
     * @param label what one value is called in error messages, e.g. "tag"
     */
    protected InternalCrudController(String label) {
        this.label = label;
    }

    protected abstract DocumentHandler<T> handler();

    /**
     * Throw a {@link ResponseStatusException} to refuse the save.
     */
    protected void checkSave(T value) {

    }

    /**
     * Throw a {@link ResponseStatusException} to refuse the delete.
     */
    protected void checkDelete(T value) {

    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String findAll() {
        // Read Mongo rather than the cache, so changes made there by hand show up.
        List<Document> values = this.loadedHandler().getStore().fetchAll().join().stream().map(Documented::toDocument).toList();

        return BackendJson.toJson(new Document("values", values));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String find(@PathVariable UUID id) {
        return BackendJson.toJson(this.load(id).toDocument());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public synchronized String save(@PathVariable UUID id, @RequestBody String body) {
        DocumentHandler<T> handler = this.loadedHandler();
        T value = InternalApi.parse(body, this.label, handler::parse);

        if (!id.equals(value.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The " + this.label + " id in the body doesn't match the URL.");
        }

        this.checkSave(value);
        handler.pushUpdate(value).join();

        return BackendJson.toJson(value.toDocument());
    }

    @DeleteMapping("/{id}")
    public synchronized ResponseEntity<Void> delete(@PathVariable UUID id) {
        T value = this.load(id);

        this.checkDelete(value);
        this.handler().pushDelete(value).join();

        return ResponseEntity.noContent().build();
    }

    private T load(UUID id) {
        T value = this.loadedHandler().getStore().fetch(id).join();

        if (value == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no " + this.label + " with that id.");

        return value;
    }

    private DocumentHandler<T> loadedHandler() {
        DocumentHandler<T> handler = this.handler();

        if (!handler.isLoaded()) throw InternalApi.starting();

        return handler;
    }

}
