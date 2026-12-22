package dev.minechase.core.api.prefix;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.backend.BackedCache;
import dev.minechase.core.api.backend.DocumentBackend;
import dev.minechase.core.api.prefix.packet.PrefixDeletePacket;
import dev.minechase.core.api.prefix.packet.PrefixUpdatePacket;
import lombok.Getter;
import org.bson.Document;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Getter
public class PrefixHandler implements IModule {

    private final Map<UUID, Prefix> prefixes;
    private MongoCollection<Document> collection;

    /**
     * Null when this server reads and writes prefixes in Mongo itself.
     */
    private final BackedCache<Prefix> backend;

    public PrefixHandler() {
        this(null);
    }

    public PrefixHandler(DocumentBackend<Prefix> backend) {
        this.prefixes = new ConcurrentHashMap<>();
        this.backend = backend == null ? null : new BackedCache<>("prefixes", backend, this.prefixes, Prefix::getId, prefix -> new Prefix(prefix.toDocument()));
    }

    /**
     * @return true if prefixes go through the backend API instead of Mongo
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

        this.collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Prefixes");

        for (Document document : this.collection.find()) {
            Prefix prefix = new Prefix(document);

            this.prefixes.put(prefix.getId(), prefix);
        }
    }

    @Override
    public void unload() {

    }

    public Prefix getPrefix(String name) {
        return this.prefixes.values().stream().filter(prefix -> prefix.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Prefix getLocalPrefix(String name) {
        return this.getLocalPrefixes().values().stream().filter(prefix -> prefix.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Map<UUID, Prefix> getLocalPrefixes() {
        return this.prefixes.values().stream().filter(IScoped::isValidLocal).collect(Collectors.toMap(
                Prefix::getId,
                prefix -> prefix
        ));
    }

    public void updatePrefix(Prefix prefix) {
        if (this.isRemote()) {
            this.backend.receiveUpdate(prefix);
            return;
        }

        this.prefixes.put(prefix.getId(), prefix);
    }

    public void removePrefix(Prefix prefix) {
        if (this.isRemote()) {
            this.backend.receiveDelete(prefix.getId());
            return;
        }

        this.prefixes.remove(prefix.getId());
    }

    public void deletePrefix(Prefix prefix) {
        this.collection.deleteOne(Filters.eq("id", prefix.getId().toString()));
    }

    public void savePrefix(Prefix prefix) {
        this.collection.replaceOne(Filters.eq("id", prefix.getId().toString()), prefix.toDocument(), new ReplaceOptions().upsert(true));
    }

    /**
     * Saves a changed prefix and tells every server. Without a backend this sends {@link PrefixUpdatePacket} as before
     * (this server saves it) and completes right away; with one, the backend saves it and publishes the packet,
     * and the future fails if it couldn't.
     */
    public CompletableFuture<Void> pushUpdate(Prefix prefix) {
        if (!this.isRemote()) {
            new PrefixUpdatePacket(prefix).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.save(prefix);
    }

    /**
     * Deletes a prefix everywhere. Same rules as {@link #pushUpdate(Prefix)}.
     */
    public CompletableFuture<Void> pushDelete(Prefix prefix) {
        if (!this.isRemote()) {
            new PrefixDeletePacket(prefix).send();
            return CompletableFuture.completedFuture(null);
        }

        return this.backend.delete(prefix);
    }

}
