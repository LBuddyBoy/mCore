package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.store.ServerStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * The details of servers that rarely change. Who is online goes over Redis instead.
 */
@RestController
@RequestMapping("/api/internal/servers")
public class InternalServerController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String findAll() {
        return InternalApi.toJson(store().fetchAll().join());
    }

    /**
     * Saves everything except whether the queue is paused, which has its own route.
     */
    @PutMapping(value = "/{name}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> save(@PathVariable String name, @RequestBody String body) {
        CoreServer server = InternalApi.parse(body, "server", CoreServer::new);

        if (!name.equals(server.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The server name in the body doesn't match the URL.");
        }

        store().save(server).join();
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{name}/queue-paused")
    public ResponseEntity<Void> setQueuePaused(@PathVariable String name, @RequestParam boolean paused) {
        this.find(name);
        store().setQueuePaused(name, paused).join();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{name}")
    public ResponseEntity<Void> delete(@PathVariable String name) {
        store().delete(this.find(name)).join();
        return ResponseEntity.noContent().build();
    }

    private CoreServer find(String name) {
        return store().fetchAll().join().stream().filter(server -> server.getName().equals(name)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no server with that name."));
    }

    private static ServerStore store() {
        return InternalApi.loaded(InternalApi.core().getServerHandler()).getStore();
    }

}
