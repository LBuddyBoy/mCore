package dev.minechase.core.api.tag;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.data.impl.MongoDataStorage;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.backend.BackedCache;
import dev.minechase.core.api.backend.DocumentBackend;
import dev.minechase.core.api.tag.packet.TagDeletePacket;
import dev.minechase.core.api.tag.packet.TagUpdatePacket;
import lombok.Getter;
import org.bson.Document;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collector;
import java.util.stream.Collectors;

@Getter
public class TagHandler implements IModule {

    private final Map<UUID, Tag> tags;
    private MongoCollection<Document> collection;

    /**
     * Null when this server reads and writes tags in Mongo itself.
     */
    private final BackedCache<Tag> backend;

    public TagHandler() {
        this(null);
    }

    public TagHandler(DocumentBackend<Tag> backend) {
        this.tags = new ConcurrentHashMap<>();
        this.backend = backend == null ? null : new BackedCache<>("tags", backend, this.tags, Tag::getId, tag -> new Tag(tag.toDocument()));
    }

    /**
     * @return true if tags go through the backend API instead of Mongo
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

        this.collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Tags");

        for (Document document : this.collection.find()) {
            Tag tag = new Tag(document);

            this.tags.put(tag.getId(), tag);
        }
    }

    @Override
    public void unload() {

    }

    public Tag getTag(String name) {
        return this.tags.values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Tag getLocalTag(String name) {
        return this.getLocalTags().values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Map<UUID, Tag> getLocalTags() {
        return this.tags.values().stream().filter(IScoped::isValidLocal).collect(Collectors.toMap(
                Tag::getId,
                tag -> tag
        ));
    }

    public void updateTag(Tag tag) {
        if (this.isRemote()) {
            this.backend.receiveUpdate(tag);
            return;
        }

        this.tags.put(tag.getId(), tag);
    }

    public void removeTag(Tag tag) {
        if (this.isRemote()) {
            this.backend.receiveDelete(tag.getId());
            return;
        }

        this.tags.remove(tag.getId());
    }

    public void deleteTag(Tag tag) {
        this.collection.deleteOne(Filters.eq("id", tag.getId().toString()));
    }

    public void saveTag(Tag tag) {
        this.collection.replaceOne(Filters.eq("id", tag.getId().toString()), tag.toDocument(), new ReplaceOptions().upsert(true));
    }

    /**
     * Saves a changed tag and tells every server. Without a backend this sends {@link TagUpdatePacket} as before
     * (this server saves it) and completes right away; with one, the backend saves it and publishes the packet,
     * and the future fails if it couldn't.
     */
    public CompletableFuture<Void> pushUpdate(Tag tag) {
        if (!this.isRemote()) {
            new TagUpdatePacket(tag).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.save(tag);
    }

    /**
     * Deletes a tag everywhere. Same rules as {@link #pushUpdate(Tag)}.
     */
    public CompletableFuture<Void> pushDelete(Tag tag) {
        if (!this.isRemote()) {
            new TagDeletePacket(tag).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.delete(tag);
    }

}
