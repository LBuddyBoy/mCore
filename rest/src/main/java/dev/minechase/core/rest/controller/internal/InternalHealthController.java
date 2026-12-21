package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.CoreAPI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class InternalHealthController {

    /**
     * Lets a game server check its URL and API key, and whether mCore has finished starting.
     */
    @GetMapping("/api/internal/health")
    public ResponseEntity<Map<String, Object>> health() {
        boolean ready = CoreAPI.initiated && CoreAPI.getInstance() != null;

        return ResponseEntity.status(ready ? 200 : 503).body(Map.of("ready", ready));
    }

}
