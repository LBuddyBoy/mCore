package dev.minechase.core.rest.controller;

import ch.qos.logback.core.util.TimeUtil;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import dev.lbuddyboy.commons.api.APIConstants;
import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.util.NumberUtils;
import dev.minechase.core.rest.model.dto.PunishmentDTO;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/leaderboards")
public class LeaderboardController {

    @GetMapping("/practice/{kitName}")
    public ResponseEntity<List<LeaderboardEntry>> getPractice(
            @PathVariable String kitName,
            @RequestParam int page,
            @RequestParam int limit
    ) {
        int skip = (page - 1) * limit;
        boolean global = kitName.equalsIgnoreCase("global");
        String collectionName = global ? "PracticeUsers" : "EloData";
        String fieldName = global ? "eloScore" : "elo";
        MongoCollection<Document> collection = CoreAPI.getInstance().getMongoHandler().getDatabase("Practice").getCollection(collectionName);
        List<Bson> filters = new ArrayList<>();

        if (!global) {
            filters.add(Filters.eq("kitName", kitName));
        }

        try (MongoCursor<Document> cursor = collection.find()
                .sort(Sorts.descending(fieldName))
                .skip(skip)
                .filter(filters.isEmpty() ? new Document() : Filters.and(filters))
                .limit(limit)
                .iterator()
        ) {
            List<LeaderboardEntry> entries = new ArrayList<>();

            while (cursor.hasNext()) {
                Document document = cursor.next();
                UUID playerUUID = UUID.fromString(document.getString("uuid"));
                String name = document.getString("name");
                String headTextureValue = document.getString("headTextureValue");
                Object value = document.get(fieldName);

                if (value instanceof Long l) {
                    entries.add(new LeaderboardEntry(playerUUID, name, headTextureValue, TimeUtils.formatLongIntoDetailedStringShort(l / 1000)));
                } else if (value instanceof Double d) {
                    entries.add(new LeaderboardEntry(playerUUID, name, headTextureValue, APIConstants.formatNumber(d)));
                } else {
                    entries.add(new LeaderboardEntry(playerUUID, name, headTextureValue, APIConstants.formatNumber((Integer) value)));
                }
            }

            return ResponseEntity.ok(entries);
        }
    }

    @GetMapping("/{databaseName}/{collectionName}/{fieldName}")
    public ResponseEntity<List<LeaderboardEntry>> getLeaderboard(
            @PathVariable String databaseName,
            @PathVariable String collectionName,
            @PathVariable String fieldName,
            @RequestParam int page,
            @RequestParam int limit
    ) {
        int skip = (page - 1) * limit;
        MongoCollection<Document> collection = CoreAPI.getInstance().getMongoHandler().getDatabase(databaseName).getCollection(collectionName);
        List<Bson> filters = new ArrayList<>();

        try (MongoCursor<Document> cursor = collection.find()
                .sort(Sorts.descending(fieldName))
                .skip(skip)
                .filter(filters.isEmpty() ? new Document() : Filters.and(filters))
                .limit(limit)
                .iterator()
        ) {
            List<LeaderboardEntry> entries = new ArrayList<>();

            while (cursor.hasNext()) {
                Document document = cursor.next();
                UUID playerUUID = UUID.fromString(document.getString("uuid"));
                String name = document.getString("name");
                Object value = document.get(fieldName);
                String headTextureValue = document.getString("headTextureValue");

                if (value instanceof Long l) {
                    entries.add(new LeaderboardEntry(playerUUID, name, headTextureValue, TimeUtils.formatLongIntoDetailedStringShort(l / 1000)));
                } else if (value instanceof Double d) {
                    entries.add(new LeaderboardEntry(playerUUID, name, headTextureValue, APIConstants.formatNumber(d)));
                } else {
                    entries.add(new LeaderboardEntry(playerUUID, name, headTextureValue, APIConstants.formatNumber((Integer) value)));
                }
            }

            return ResponseEntity.ok(entries);
        }
    }

    public record LeaderboardEntry(UUID key, String name, String headTextureValue, Object value) {
    }

}
