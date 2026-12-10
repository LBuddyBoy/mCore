package dev.minechase.core.api.punishment.cache;

import com.github.benmanes.caffeine.cache.AsyncCacheLoader;
import com.mongodb.client.model.Filters;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.punishment.model.Punishment;
import org.bson.conversions.Bson;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

public class PunishmentCacheLoader implements AsyncCacheLoader<UUID, List<Punishment>> {

    @Override
    public CompletableFuture<? extends List<Punishment>> asyncLoad(UUID owner, Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Bson bson = Filters.eq("targetUUID", owner.toString());

                return CoreAPI.getInstance().getPunishmentHandler().getCollection().find(bson).map(Punishment::new).into(new CopyOnWriteArrayList<>());
            } catch (Exception e) {
                e.printStackTrace();
                // Fail the load so Caffeine retries next time instead of caching an empty list.
                throw new CompletionException(e);
            }
        }, CoreAPI.POOL);
    }

}
