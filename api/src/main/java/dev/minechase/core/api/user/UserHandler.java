package dev.minechase.core.api.user;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendRetry;
import dev.minechase.core.api.backend.MongoUserStore;
import dev.minechase.core.api.backend.UserStore;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.model.UserChanges;
import dev.minechase.core.api.util.UUIDUtils;
import lombok.AccessLevel;
import lombok.Getter;
import org.bson.Document;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Getter
public class UserHandler implements IModule {

    private static final long RANKS_TIMEOUT_SECONDS = 5;
    private static final long LOGIN_TIMEOUT_SECONDS = 10;
    private static final long UNLOAD_TIMEOUT_SECONDS = 15;

    /**
     * The players on this server.
     */
    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final UserStore store;
    private volatile boolean loaded;

    /**
     * What was saved in the last minute, for players who are still logging in when the packet arrives.
     */
    @Getter(AccessLevel.NONE)
    private final Cache<UUID, Document> recentlySaved = Caffeine.newBuilder().expireAfterWrite(1, TimeUnit.MINUTES).build();

    public UserHandler() {
        this(new MongoUserStore());
    }

    public UserHandler(UserStore store) {
        this.store = store;
    }

    @Override
    public void load() {
        this.store.prepare();
        this.loaded = true;
    }

    @Override
    public void unload() {
        try {
            CompletableFuture.allOf(this.users.values().stream()
                    .map(user -> this.save(user).exceptionally(throwable -> {
                        this.warnNotSaved(user, throwable);
                        return null;
                    }))
                    .toArray(CompletableFuture[]::new)).get(UNLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            CoreAPI.getInstance().warning("Gave up saving the players who were online: " + e);
        }
    }

    /**
     * Fetches a player who is on this server (This will not query a database)
     *
     * @param playerUUID players uuid to fetch
     * @return null if they aren't on this server
     */

    public User getUser(UUID playerUUID) {
        return this.users.get(playerUUID);
    }

    public CompletableFuture<User> getOrCreateAsync(String name) {
        if (UUIDCache.getNamesToUuids().containsKey(name.toLowerCase())) {
            return this.getOrCreateAsync(UUIDCache.getNamesToUuids().get(name.toLowerCase()));
        }
        if (CoreAPI.getInstance().isHytale()) {
            return UUIDUtils.fetchHytaleUUID(name).getFuture().thenCompose(uuid -> loadUser(uuid, name)).thenCompose(this::withRanks);
        }

        return UUIDUtils.fetchUUID(name).getFuture().thenCompose(uuid -> loadUser(uuid, name)).thenCompose(this::withRanks);
    }

    public CompletableFuture<User> getOrCreateAsync(UUID uuid) {
        User online = this.getUser(uuid);

        if (online != null) return CompletableFuture.completedFuture(online);
        if (CoreAPI.getInstance().isHytale()) {
            return UUIDUtils.fetchHytaleName(uuid).getFuture().thenCompose(name -> loadUser(uuid, name)).thenCompose(this::withRanks);
        }

        return UUIDUtils.fetchName(uuid).getFuture().thenCompose(name -> loadUser(uuid, name)).thenCompose(this::withRanks);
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
     * Reads the user from the store, or creates them, without working out their ranks.
     */
    public CompletableFuture<User> loadUser(UUID uuid, String name) {
        return this.store.load(uuid, name).thenApply(document -> {
            User user = new User(uuid, name == null ? document.getString("name") : name);

            user.load(document);
            return user;
        });
    }

    /**
     * Loads a player who is logging in, with their ranks. Blocking, for logins, which run off the main thread.
     *
     * @return null if they couldn't be loaded; don't let them in, because nothing works without their profile
     */
    public User loadForLogin(UUID uuid, String name) {
        try {
            User user = this.loadUser(uuid, name).get(LOGIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            this.awaitRanks(user);
            return user;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            CoreAPI.getInstance().warning("Couldn't load " + name + " from " + this.store.getSource() + ", so they can't join: " + e);
        }

        return null;
    }

    /**
     * Adds a player who is joining this server.
     */
    public void addUser(User user) {
        this.users.put(user.getUniqueId(), user);

        // The server they come from may have saved them while they were being loaded.
        Document saved = this.recentlySaved.getIfPresent(user.getUniqueId());

        if (saved != null) this.applySaved(user, saved);
    }

    /**
     * Saves what changed about a user. Repeats of the same call are combined.
     *
     * @return fails if it couldn't be saved; the changes are then still part of the user and go along with the next save
     */
    public CompletableFuture<Void> save(User user) {
        return user.getSaveQueue().add(() -> this.saveChanges(user));
    }

    /**
     * Same as {@link #save(User)}, but tries again for a few minutes and logs it if that doesn't help.
     */
    public void saveInBackground(User user) {
        BackendRetry.run(() -> this.save(user)).exceptionally(throwable -> {
            this.warnNotSaved(user, throwable);
            return null;
        });
    }

    private CompletableFuture<Void> saveChanges(User user) {
        UserChanges changes = user.getUnsavedChanges();

        if (changes.isEmpty()) return CompletableFuture.completedFuture(null);

        return this.store.save(user.getUniqueId(), user.getName(), changes).thenAccept(saved -> this.applySaved(user, saved));
    }

    private void warnNotSaved(User user, Throwable throwable) {
        CoreAPI.getInstance().warning("Couldn't save " + user.getName() + " to " + this.store.getSource() + ": " + throwable);
    }

    /**
     * Called on every server after a user was saved anywhere.
     */
    public void applySaved(Document saved) {
        UUID playerUUID = UUID.fromString(saved.getString("uniqueId"));

        this.recentlySaved.asMap().merge(playerUUID, saved, (first, second) -> User.getRevision(first) > User.getRevision(second) ? first : second);

        User user = this.getUser(playerUUID);

        if (user != null) this.applySaved(user, saved);
    }

    private void applySaved(User user, Document saved) {
        UserChanges changes = user.applySaved(saved);

        if (!changes.isEmpty() && this.getUser(user.getUniqueId()) == user) this.onChangedElsewhere(user, changes);
    }

    /**
     * Called after another server changed a player who is on this one.
     */
    protected void onChangedElsewhere(User user, UserChanges changes) {

    }

}
