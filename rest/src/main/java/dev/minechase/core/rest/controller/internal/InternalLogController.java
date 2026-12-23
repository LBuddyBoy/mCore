package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import dev.minechase.core.api.log.store.LogStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/**
 * Logs. Searches return the newest matches first, see {@link LogQuery}.
 */
@RestController
@RequestMapping("/api/internal/logs")
public class InternalLogController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public String find(
            @RequestParam(required = false) UUID target,
            @RequestParam(required = false) UUID sender,
            @RequestParam(required = false) String server,
            @RequestParam(required = false) CoreLogType type,
            @RequestParam(required = false) Long before,
            @RequestParam(required = false) UUID beforeId,
            @RequestParam(defaultValue = "0") int limit
    ) {
        return InternalApi.toJson(store().find(new LogQuery(target, sender, server, type, before, beforeId, limit)).join());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> save(@PathVariable UUID id, @RequestBody String body) {
        CoreLog log = InternalApi.parse(body, "log", CoreLog::fromDocument);

        if (!id.equals(log.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The log id in the body doesn't match the URL.");
        }

        store().save(log).join();

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        store().delete(id).join();

        return ResponseEntity.noContent().build();
    }

    /**
     * Deletes every log of one type. The type is required, so this can't clear all logs by accident.
     */
    @DeleteMapping
    public ResponseEntity<Void> deleteAll(@RequestParam CoreLogType type) {
        store().deleteAll(type).join();

        return ResponseEntity.noContent().build();
    }

    private static LogStore store() {
        return InternalApi.loaded(InternalApi.core().getLogHandler()).getStore();
    }

}
