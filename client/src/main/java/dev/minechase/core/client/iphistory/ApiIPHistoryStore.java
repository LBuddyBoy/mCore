package dev.minechase.core.client.iphistory;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.IPHistoryStore;
import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.iphistory.model.HistoricalIP;
import dev.minechase.core.client.BackendClient;
import dev.minechase.core.client.BackendException;
import org.bson.Document;
import retrofit2.Response;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Reads and saves IP history through the backend API.
 */
public class ApiIPHistoryStore implements IPHistoryStore {

    private final IPHistoryService service;

    public ApiIPHistoryStore(BackendClient client) {
        this.service = client.create(IPHistoryService.class);
    }

    @Override
    public String getSource() {
        return BackendClient.SOURCE;
    }

    @Override
    public CompletableFuture<List<HistoricalIP>> fetchAll(UUID playerUUID) {
        return this.service.findAll(playerUUID.toString()).thenApply(response -> parseList(response, HistoricalIP::new));
    }

    @Override
    public CompletableFuture<HistoricalIP> addLogin(UUID playerUUID, String ipAddress, long loginAt, boolean changed) {
        return this.service.addLogin(playerUUID.toString(), ipAddress, loginAt, changed)
                .thenApply(response -> new HistoricalIP(BackendJson.parse(BackendException.check(response))));
    }

    @Override
    public CompletableFuture<List<Alt>> fetchAlts(UUID playerUUID, String ipAddress) {
        return this.service.findAlts(playerUUID.toString(), ipAddress).thenApply(response -> parseList(response,
                document -> new Alt(UUID.fromString(document.getString("uniqueId")), document.getString("name"))));
    }

    private static <T> List<T> parseList(Response<String> response, Function<Document, T> parser) {
        return BackendJson.parse(BackendException.check(response)).getList("values", Document.class).stream().map(parser).toList();
    }

}
