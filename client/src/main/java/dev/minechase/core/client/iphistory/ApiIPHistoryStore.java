package dev.minechase.core.client.iphistory;

import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.iphistory.model.HistoricalIP;
import dev.minechase.core.api.iphistory.store.IPHistoryStore;
import dev.minechase.core.client.ApiStore;
import dev.minechase.core.client.BackendClient;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and saves IP history through the backend API.
 */
public class ApiIPHistoryStore extends ApiStore<IPHistoryService> implements IPHistoryStore {

    public ApiIPHistoryStore(BackendClient client) {
        super(client, IPHistoryService.class);
    }

    @Override
    public CompletableFuture<List<HistoricalIP>> fetchAll(UUID playerUUID) {
        return this.service.findAll(playerUUID.toString()).thenApply(response -> parseList(response, HistoricalIP::new));
    }

    @Override
    public CompletableFuture<HistoricalIP> addLogin(UUID playerUUID, String ipAddress, long loginAt, boolean changed) {
        return this.service.addLogin(playerUUID.toString(), ipAddress, loginAt, changed)
                .thenApply(response -> new HistoricalIP(parse(response)));
    }

    @Override
    public CompletableFuture<List<Alt>> fetchAlts(UUID playerUUID, String ipAddress) {
        return this.service.findAlts(playerUUID.toString(), ipAddress).thenApply(response -> parseList(response,
                document -> new Alt(UUID.fromString(document.getString("uniqueId")), document.getString("name"))));
    }

}
