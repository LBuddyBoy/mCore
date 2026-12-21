package dev.minechase.core.client.rank;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.RankBackend;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ApiRankBackend implements RankBackend {

    private final RankService service;

    public ApiRankBackend(BackendClient client) {
        this.service = client.create(RankService.class);
    }

    @Override
    public CompletableFuture<List<Rank>> fetchAll() {
        return this.service.findAll().thenApply(response -> {
            Document document = BackendJson.parse(BackendException.check(response));

            return document.getList("ranks", Document.class).stream().map(Rank::new).toList();
        });
    }

    @Override
    public CompletableFuture<Rank> fetch(UUID id) {
        return this.service.find(id.toString()).thenApply(response -> {
            if (response.code() == 404) return null;

            return new Rank(BackendJson.parse(BackendException.check(response)));
        });
    }

    @Override
    public CompletableFuture<Void> save(Rank rank) {
        return this.service.save(rank.getId().toString(), BackendJson.toJson(rank.toDocument()))
                .thenAccept(BackendException::check);
    }

    @Override
    public CompletableFuture<Void> delete(UUID id) {
        return this.service.delete(id.toString()).thenAccept(BackendException::check);
    }

}
