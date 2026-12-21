package dev.minechase.core.rest.controller.internal;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.ICoreAPI;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.prefix.packet.PrefixDeletePacket;
import dev.minechase.core.api.prefix.packet.PrefixUpdatePacket;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.tag.packet.KillTagDeletePacket;
import dev.minechase.core.api.tag.packet.KillTagUpdatePacket;
import dev.minechase.core.api.tag.packet.TagDeletePacket;
import dev.minechase.core.api.tag.packet.TagUpdatePacket;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Tags, kill tags and prefixes for game servers that use the backend instead of Mongo.
 * <p>
 * They all work the same way, so one controller serves {@code /api/internal/{kind}} for each kind below.
 * Writes are saved to Mongo first, then published as the usual update/delete packet with no execute server,
 * so every server (including the one that asked) only updates its cache.
 */
@RestController
@RequestMapping(value = "/api/internal", produces = MediaType.APPLICATION_JSON_VALUE)
public class InternalDocumentSetController {

    private static final Map<String, SetType<?>> TYPES = Map.of(
            "tags", new SetType<>(
                    "tag", Tag::new, Tag::getId,
                    core -> core.getTagHandler().getCollection(),
                    (core, tag) -> {
                        core.getTagHandler().saveTag(tag);
                        core.getTagHandler().updateTag(tag);
                        new TagUpdatePacket(tag, null).send();
                    },
                    (core, tag) -> {
                        core.getTagHandler().removeTag(tag);
                        core.getTagHandler().deleteTag(tag);
                        new TagDeletePacket(tag, null).send();
                    }
            ),
            "kill-tags", new SetType<>(
                    "kill tag", KillTag::new, KillTag::getId,
                    core -> core.getKillTagHandler().getCollection(),
                    (core, tag) -> {
                        core.getKillTagHandler().saveTag(tag);
                        core.getKillTagHandler().updateTag(tag);
                        new KillTagUpdatePacket(tag, null).send();
                    },
                    (core, tag) -> {
                        core.getKillTagHandler().removeTag(tag);
                        core.getKillTagHandler().deleteTag(tag);
                        new KillTagDeletePacket(tag, null).send();
                    }
            ),
            "prefixes", new SetType<>(
                    "prefix", Prefix::new, Prefix::getId,
                    core -> core.getPrefixHandler().getCollection(),
                    (core, prefix) -> {
                        core.getPrefixHandler().savePrefix(prefix);
                        core.getPrefixHandler().updatePrefix(prefix);
                        new PrefixUpdatePacket(prefix, null).send();
                    },
                    (core, prefix) -> {
                        core.getPrefixHandler().removePrefix(prefix);
                        core.getPrefixHandler().deletePrefix(prefix);
                        new PrefixDeletePacket(prefix, null).send();
                    }
            )
    );

    @GetMapping("/{kind:tags|kill-tags|prefixes}")
    public String findAll(@PathVariable String kind) {
        return type(kind).findAll(core());
    }

    @GetMapping("/{kind:tags|kill-tags|prefixes}/{id}")
    public ResponseEntity<String> find(@PathVariable String kind, @PathVariable UUID id) {
        String json = type(kind).find(core(), id);

        return json == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(json);
    }

    @PutMapping(value = "/{kind:tags|kill-tags|prefixes}/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public synchronized String save(@PathVariable String kind, @PathVariable UUID id, @RequestBody String body) {
        return type(kind).save(core(), id, body);
    }

    @DeleteMapping("/{kind:tags|kill-tags|prefixes}/{id}")
    public synchronized ResponseEntity<Void> delete(@PathVariable String kind, @PathVariable UUID id) {
        return type(kind).delete(core(), id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    private static SetType<?> type(String kind) {
        SetType<?> type = TYPES.get(kind);

        if (type == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        return type;
    }

    static ICoreAPI core() {
        if (!CoreAPI.initiated || CoreAPI.getInstance() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mCore is still starting.");
        }

        return CoreAPI.getInstance();
    }

    private record SetType<T extends Documented>(
            String label,
            Function<Document, T> parser,
            Function<T, UUID> idOf,
            Function<ICoreAPI, MongoCollection<Document>> collection,
            BiConsumer<ICoreAPI, T> saveAndPublish,
            BiConsumer<ICoreAPI, T> deleteAndPublish
    ) {

        String findAll(ICoreAPI core) {
            List<Document> values = new ArrayList<>();

            for (Document document : this.collection(core).find()) {
                values.add(this.parser.apply(document).toDocument());
            }

            return BackendJson.toJson(new Document("values", values));
        }

        String find(ICoreAPI core, UUID id) {
            T value = this.load(core, id);

            return value == null ? null : BackendJson.toJson(value.toDocument());
        }

        String save(ICoreAPI core, UUID id, String body) {
            T value;

            try {
                value = this.parser.apply(BackendJson.parse(body));
            } catch (Exception e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body is not a valid " + this.label + ": " + e.getMessage());
            }

            if (!id.equals(this.idOf.apply(value))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The " + this.label + " id in the body doesn't match the URL.");
            }

            // No duplicate-name check: names only need to be unique within a scope, which the commands already check.
            this.saveAndPublish.accept(core, value);

            return BackendJson.toJson(value.toDocument());
        }

        boolean delete(ICoreAPI core, UUID id) {
            T value = this.load(core, id);

            if (value == null) return false;

            this.deleteAndPublish.accept(core, value);
            return true;
        }

        private T load(ICoreAPI core, UUID id) {
            Document document = this.collection(core).find(Filters.eq("id", id.toString())).first();

            return document == null ? null : this.parser.apply(document);
        }

        private MongoCollection<Document> collection(ICoreAPI core) {
            MongoCollection<Document> collection = this.collection.apply(core);

            if (collection == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mCore is still starting.");

            return collection;
        }

    }

}
