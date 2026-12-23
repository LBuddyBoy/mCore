package dev.minechase.core.api.user;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptionDefaults;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.api.data.impl.RedisDataStorage;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.user.cache.RedisUserCache;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.packet.UserUpdatePacket;
import dev.minechase.core.api.util.UUIDUtils;
import lombok.Getter;
import org.bson.Document;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

@Getter
public class UserHandler implements IModule {

    private static final long RANKS_TIMEOUT_SECONDS = 5;

    private Map<UUID, User> users;
    private MongoCollection<Document> collection;
    private RedisUserCache cache;

    @Override
    public void load() {
        this.users = new ConcurrentHashMap<>();
        this.collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("Users");
        this.collection.createIndex(new Document("uniqueId", -1), new IndexOptions()
                .unique(true));
        this.collection.createIndex(new Document("name", -1));
        this.collection.createIndex(new Document("currentIpAddress", 1));
        this.cache = new RedisUserCache();
    }

    @Override
    public void unload() {
        // Save directly: a packet sent during shutdown may never be handled.
        this.users.values().forEach(user -> {
            if (CoreAPI.getInstance().isProxy()) {
                user.save(false);
                return;
            }

            new UserUpdatePacket(user).persist();
        });
    }

    /**
     * Fetches a user based on the cache (This will not query a database)
     *
     * @param playerUUID players uuid to fetch
     * @return a user based on the cache
     */

    public User getUser(UUID playerUUID) {
        return this.users.getOrDefault(playerUUID, null);
    }

    public CompletableFuture<User> getOrCreateAsync(String name) {
        if (UUIDCache.getNamesToUuids().containsKey(name.toLowerCase())) {
            return this.getOrCreateAsync(UUIDCache.getNamesToUuids().get(name.toLowerCase()));
        }
        if (CoreAPI.getInstance().isHytale()) {
            return UUIDUtils.fetchHytaleUUID(name).thenApplyAsync(uuid -> loadUser(uuid, name)).thenCompose(this::withRanks);
        }

        return UUIDUtils.fetchUUID(name).thenApplyAsync(uuid -> loadUser(uuid, name)).thenCompose(this::withRanks);
    }

    public CompletableFuture<User> getOrCreateAsync(UUID uuid) {
        if (this.users.containsKey(uuid)) return CompletableFuture.completedFuture(this.users.get(uuid));
        if (this.cache.exists(uuid)) return this.withRanks(this.cache.loadUser(uuid));
        if (CoreAPI.getInstance().isHytale()) {
            return UUIDUtils.fetchHytaleName(uuid).thenApplyAsync(name -> loadUser(uuid, name)).thenCompose(this::withRanks);
        }

        return UUIDUtils.fetchName(uuid).thenApplyAsync(name -> loadUser(uuid, name)).thenCompose(this::withRanks);
    }

    /**
     * Works out a loaded user's ranks before anyone uses them. If that fails, the user keeps the saved rank if it
     * counts on this server, or the default rank.
     */
    private CompletableFuture<User> withRanks(User user) {
        if (user == null) return CompletableFuture.completedFuture(null);

        return user.updateActiveGrant().handle((grant, throwable) -> {
            if (throwable != null) {
                CoreAPI.getInstance().warning("Couldn't load " + user.getName() + "'s grants: " + throwable);
            }

            return user;
        });
    }

    /**
     * Same as {@link #withRanks(User)}, but waits for it. For logins, which run off the main thread.
     */
    public void awaitRanks(User user) {
        try {
            this.withRanks(user).get(RANKS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            CoreAPI.getInstance().warning("Gave up waiting for " + user.getName() + "'s grants: " + e);
        }
    }

    /**
     * Reads the user from the database without working out their ranks.
     */
    public User loadUser(UUID uuid, String name) {
        User user = new User(uuid, name);
        Document document = this.collection.find(Filters.eq("uniqueId", uuid.toString())).first();

        if (document != null) {
            user.load(document);
        } else {
            return this.saveUser(user);
        }

        return user;
    }

    public User saveUser(User user) {
        this.saveUser(user.getUniqueId(), user.toDocument());
        return user;
    }

    public void saveUser(UUID uuid, Document document) {
        this.collection.replaceOne(Filters.eq("uniqueId", uuid.toString()), document, new ReplaceOptions().upsert(true));
    }

    /**
     * Loads every known user, without working out their ranks.
     */
    public CompletableFuture<List<User>> fetchUsersAsync() {
        return CompletableFuture.supplyAsync(() -> UUIDCache.getUuidToNames().entrySet().stream().map(entry -> loadUser(entry.getKey(), entry.getValue())).toList());
    }

    public CompletableFuture<List<User>> fetchAlts(User user) {
        return this.fetchUsersAsync().thenApplyAsync(users -> users.stream().filter(other -> !other.getUniqueId().equals(user.getUniqueId()) && user.getCurrentIpAddress() != null && other.getCurrentIpAddress() != null && other.getCurrentIpAddress().equals(user.getCurrentIpAddress())).toList());
    }

}
