package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.UserStore;
import dev.minechase.core.api.user.UserHandler;
import dev.minechase.core.api.user.model.UserChanges;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Players' profiles, with everything game servers need, including two-factor secrets. Bodies are {@link BackendJson}
 * strings.
 */
@RestController
@RequestMapping("/api/internal/users/{player}")
public class InternalUserController {

    /**
     * A POST because it creates players who don't exist yet.
     */
    @PostMapping(value = "/load", produces = MediaType.APPLICATION_JSON_VALUE)
    public String load(@PathVariable UUID player, @RequestParam(required = false) String name) {
        return BackendJson.toJson(store().load(player, name).join());
    }

    /**
     * Saves only the changes in the body, so servers can't undo each other's. Safe to repeat.
     */
    @PatchMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public String save(@PathVariable UUID player, @RequestParam(required = false) String name, @RequestBody String body) {
        UserChanges changes = InternalApi.parse(body, "user changes", UserChanges::fromDocument);

        return BackendJson.toJson(store().save(player, name, changes).join());
    }

    private static UserStore store() {
        UserHandler handler = InternalApi.core().getUserHandler();

        if (!handler.isLoaded()) throw InternalApi.starting();

        return handler.getStore();
    }

}
