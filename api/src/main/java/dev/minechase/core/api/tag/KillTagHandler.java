package dev.minechase.core.api.tag;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.backend.BackedCache;
import dev.minechase.core.api.backend.DocumentBackend;
import dev.minechase.core.api.tag.packet.KillTagDeletePacket;
import dev.minechase.core.api.tag.packet.KillTagUpdatePacket;
import lombok.Getter;
import org.bson.Document;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Getter
public class KillTagHandler implements IModule {

    private final Map<UUID, KillTag> tags;
    private MongoCollection<Document> collection;

    /**
     * Null when this server reads and writes kill tags in Mongo itself.
     */
    private final BackedCache<KillTag> backend;

    public KillTagHandler() {
        this(null);
    }

    public KillTagHandler(DocumentBackend<KillTag> backend) {
        this.tags = new ConcurrentHashMap<>();
        this.backend = backend == null ? null : new BackedCache<>("kill tags", backend, this.tags, KillTag::getId, tag -> new KillTag(tag.toDocument()));
    }

    /**
     * @return true if kill tags go through the backend API instead of Mongo
     */
    public boolean isRemote() {
        return this.backend != null;
    }

    @Override
    public void load() {
        if (this.isRemote()) {
            this.backend.load();
            return;
        }

        this.collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("KillTags");

        for (Document document : this.collection.find()) {
            KillTag tag = new KillTag(document);

            this.tags.put(tag.getId(), tag);
        }
    }

    @Override
    public void unload() {

    }

    public KillTag getTag(String name) {
        return this.tags.values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public KillTag getLocalTag(String name) {
        return this.getLocalTags().values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Map<UUID, KillTag> getLocalTags() {
        return this.tags.values().stream().filter(IScoped::isValidLocal).collect(Collectors.toMap(
                KillTag::getId,
                tag -> tag
        ));
    }

    public void updateTag(KillTag tag) {
        if (this.isRemote()) {
            this.backend.receiveUpdate(tag);
            return;
        }

        this.tags.put(tag.getId(), tag);
    }

    public void removeTag(KillTag tag) {
        if (this.isRemote()) {
            this.backend.receiveDelete(tag.getId());
            return;
        }

        this.tags.remove(tag.getId());
    }

    public void deleteTag(KillTag tag) {
        this.collection.deleteOne(Filters.eq("id", tag.getId().toString()));
    }

    public void saveTag(KillTag tag) {
        this.collection.replaceOne(Filters.eq("id", tag.getId().toString()), tag.toDocument(), new ReplaceOptions().upsert(true));
    }

    /**
     * Saves a changed tag and tells every server. Without a backend this sends {@link KillTagUpdatePacket} as before
     * (this server saves it) and completes right away; with one, the backend saves it and publishes the packet,
     * and the future fails if it couldn't.
     */
    public CompletableFuture<Void> pushUpdate(KillTag tag) {
        if (!this.isRemote()) {
            new KillTagUpdatePacket(tag).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.save(tag);
    }

    /**
     * Deletes a tag everywhere. Same rules as {@link #pushUpdate(KillTag)}.
     */
    public CompletableFuture<Void> pushDelete(KillTag tag) {
        if (!this.isRemote()) {
            new KillTagDeletePacket(tag).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.delete(tag);
    }

}
