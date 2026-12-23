package dev.minechase.core.api.sync;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.backend.SyncStore;
import dev.minechase.core.api.sync.model.SyncCode;
import dev.minechase.core.api.sync.model.SyncLink;
import org.bson.Document;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Links players to their account on another service. A player asks for a code in game, then enters it on the other side.
 * <p>
 * {@link SyncStore} decides where links and codes are saved. Links are kept in memory for a while after they are used,
 * and packets only update that memory. Codes are always read from the store.
 */
public abstract class SyncHandler<T extends Documented & SyncLink> implements IModule {

    private final SyncStore<T> store;
    private final Function<Document, T> parser;
    private final AsyncLoadingCache<UUID, T> byPlayer;
    private final AsyncLoadingCache<String, T> byAccount;
    private volatile boolean loaded;

    protected SyncHandler(SyncStore<T> store, Function<Document, T> parser) {
        this.store = store;
        this.parser = parser;
        // Players without a link aren't kept in memory, and neither are failed lookups.
        this.byPlayer = Caffeine.newBuilder().expireAfterAccess(10, TimeUnit.MINUTES).buildAsync((playerUUID, executor) -> store.fetchByPlayer(playerUUID));
        this.byAccount = Caffeine.newBuilder().expireAfterAccess(10, TimeUnit.MINUTES).buildAsync((accountId, executor) -> store.fetchByAccount(accountId));
    }

    @Override
    public void load() {
        this.store.prepare();
        this.loaded = true;
    }

    @Override
    public void unload() {
    }

    public SyncStore<T> getStore() {
        return this.store;
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public T parse(Document document) {
        return this.parser.apply(document);
    }

    /**
     * @return the player's link, or null if they have none. Fails if that can't be checked.
     */
    public CompletableFuture<T> getSyncInformation(UUID playerUUID) {
        return this.byPlayer.get(playerUUID);
    }

    /**
     * @return the link of an account on the other service, or null if it has none. Fails if that can't be checked.
     */
    public CompletableFuture<T> getSyncInformation(String accountId) {
        return this.byAccount.get(accountId);
    }

    /**
     * @return the player's unused code, or a new one if they have none
     */
    public CompletableFuture<SyncCode> createCode(UUID playerUUID) {
        return this.store.createCode(playerUUID);
    }

    /**
     * @return the code, or null if it doesn't exist or was used
     */
    public CompletableFuture<SyncCode> getSyncCode(int code) {
        return this.store.fetchCode(code);
    }

    /**
     * Uses up a code and saves the link it was for.
     *
     * @return false if someone else used the code first, so nothing was linked
     */
    public CompletableFuture<Boolean> redeemCode(SyncCode code, T link) {
        return this.store.deleteCode(code).thenCompose(deleted -> {
            if (!deleted) return CompletableFuture.completedFuture(false);

            return this.pushLink(link).thenApply(ignored -> true);
        });
    }

    /**
     * Saves a link, then tells every server. If it can't be saved, the future fails and nothing changes.
     */
    public CompletableFuture<Void> pushLink(T link) {
        return this.store.save(link).thenRun(() -> this.receiveLink(link));
    }

    /**
     * Deletes a link, then tells every server. If it can't be deleted, the future fails and the player stays linked.
     */
    public CompletableFuture<Void> pushUnlink(T link) {
        return this.store.delete(link).thenRun(() -> this.forget(link));
    }

    /**
     * Handles an update packet. Only updates this server's cache; use {@link #pushLink} to save.
     */
    public void receiveLink(T link) {
        CompletableFuture<T> previous = this.byPlayer.getIfPresent(link.getPlayerUUID());

        if (previous != null) {
            previous.thenAccept(old -> {
                if (old != null && !old.getAccountId().equals(link.getAccountId())) this.byAccount.synchronous().invalidate(old.getAccountId());
            });
        }

        this.byPlayer.put(link.getPlayerUUID(), CompletableFuture.completedFuture(link));
        this.byAccount.put(link.getAccountId(), CompletableFuture.completedFuture(link));
    }

    /**
     * Handles a remove packet. Only updates this server's cache; use {@link #pushUnlink} to delete.
     */
    public void receiveUnlink(T link) {
        this.forget(link);
    }

    /**
     * Called on every server after a player was linked with a code.
     */
    public void onUserSynced(T link) {
    }

    private void forget(T link) {
        this.byPlayer.synchronous().invalidate(link.getPlayerUUID());
        this.byAccount.synchronous().invalidate(link.getAccountId());
    }

}
