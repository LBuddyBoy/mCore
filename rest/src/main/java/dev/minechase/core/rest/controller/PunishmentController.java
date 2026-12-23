package dev.minechase.core.rest.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.BsonField;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.rest.model.dto.PunishmentDTO;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/20/2025
 */

@RestController
@RequestMapping("/api/punishments")
public class PunishmentController {

    @GetMapping
    public ResponseEntity<List<PunishmentDTO>> getPunishments(
            @RequestParam int page,
            @RequestParam int limit,
            @RequestParam(required = false) String punishmentType,
            @RequestParam(required = false) String serverName,
            @RequestParam(required = false) String targetName,
            @RequestParam(required = false) String targetUUID,
            @RequestParam(required = false) String server
    ) {
        int skip = (page - 1) * limit;
        MongoCollection<Document> collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Punishments");
        List<Bson> filters = new ArrayList<>();

        if (serverName != null && !serverName.isBlank()) {
            filters.add(Filters.eq("server", serverName));
        }

        if (punishmentType != null && !punishmentType.isBlank()) {
            filters.add(Filters.eq("type", punishmentType.toUpperCase()));
        }

        if (targetUUID != null && !targetUUID.isBlank()) {
            filters.add(Filters.eq("targetUUID", targetUUID));
        }

        if (targetName != null && !targetName.isBlank()) {
            UUID uuid = UUIDUtils.fetchUUID(targetName).getFuture().join();

            if (uuid != null) {
                filters.add(Filters.eq("targetUUID", uuid.toString()));
            }
        }

        if (server != null && !server.isBlank()) {
            filters.add(Filters.eq("server", server));
        }

        try (MongoCursor<Document> cursor = collection.find()
                .sort(Sorts.descending("sentAt"))
                .skip(skip)
                .filter(filters.isEmpty() ? new Document() : Filters.and(filters))
                .limit(limit)
                .iterator()
        ) {
            List<PunishmentDTO> results = new ArrayList<>();

            while (cursor.hasNext()) {
                Punishment punishment = new Punishment(cursor.next());

                results.add(new PunishmentDTO(punishment));
            }

            return ResponseEntity.ok(results);
        }

    }

}
