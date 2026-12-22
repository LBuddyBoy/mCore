package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.rank.packet.RankDeletePacket;
import dev.minechase.core.api.rank.packet.RankUpdatePacket;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ranks for game servers that use the backend instead of Mongo.
 * <p>
 * Writes are saved to Mongo first, then published as RankUpdatePacket / RankDeletePacket with no
 * execute server, so every server (including the one that asked) only updates its cache.
 * Bodies are {@link BackendJson} strings.
 */
@RestController
@RequestMapping(value = "/api/internal/ranks", produces = MediaType.APPLICATION_JSON_VALUE)
public class InternalRankController {

    @GetMapping
    public String findAll() {
        RankHandler rankHandler = rankHandler();
        List<Document> ranks = new ArrayList<>();

        for (Document document : rankHandler.getCollection().find()) {
            ranks.add(new Rank(document).toDocument());
        }

        return BackendJson.toJson(new Document("ranks", ranks));
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> find(@PathVariable UUID id) {
        Document document = rankHandler().getCollection().find(new Document("id", id.toString())).first();

        if (document == null) return ResponseEntity.notFound().build();

        return ResponseEntity.ok(BackendJson.toJson(new Rank(document).toDocument()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public synchronized String save(@PathVariable UUID id, @RequestBody String body) {
        RankHandler rankHandler = rankHandler();
        Rank rank;

        try {
            rank = new Rank(BackendJson.parse(body));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body is not a valid rank: " + e.getMessage());
        }

        if (!id.equals(rank.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rank id in the body doesn't match the URL.");
        }

        Rank sameName = rankHandler.getRank(rank.getName());

        if (sameName != null && !sameName.getId().equals(rank.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A rank named '" + rank.getName() + "' already exists.");
        }

        Rank current = rankHandler.getRankById(id);

        if (current != null && current.isDefaultRank() && !rank.isDefaultRank()
                && rankHandler.getRanks().values().stream().noneMatch(other -> other.isDefaultRank() && !other.getId().equals(id))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There has to be a default rank. Make another rank the default first.");
        }

        rankHandler.saveRank(rank);
        rankHandler.updateRank(rank);
        new RankUpdatePacket(rank, null).send();

        return BackendJson.toJson(rank.toDocument());
    }

    @DeleteMapping("/{id}")
    public synchronized ResponseEntity<Void> delete(@PathVariable UUID id) {
        RankHandler rankHandler = rankHandler();
        Rank rank = rankHandler.getRankById(id);

        if (rank == null) {
            Document document = rankHandler.getCollection().find(new Document("id", id.toString())).first();
            if (document == null) return ResponseEntity.notFound().build();

            rank = new Rank(document);
        }

        if (rank.isDefaultRank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The default rank can't be deleted.");
        }

        rankHandler.removeRank(rank);
        rankHandler.deleteRank(rank);
        rankHandler.removeGrantsOfDeletedRanks();
        new RankDeletePacket(rank, null).send();

        return ResponseEntity.noContent().build();
    }

    private static RankHandler rankHandler() {
        if (!CoreAPI.initiated || CoreAPI.getInstance() == null || CoreAPI.getInstance().getRankHandler().getCollection() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mCore is still starting.");
        }

        return CoreAPI.getInstance().getRankHandler();
    }

}
