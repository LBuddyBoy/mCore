package dev.minechase.core.client.player;

import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.punishment.store.PunishmentStore;
import dev.minechase.core.client.BackendClient;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and saves punishments through the backend API.
 */
public class ApiPunishmentStore extends ApiPlayerDocumentStore<Punishment> implements PunishmentStore {

    public ApiPunishmentStore(BackendClient client) {
        super(client, "punishments", Punishment::new);
    }

    @Override
    public CompletableFuture<List<Punishment>> fetchByIp(String ipAddress) {
        return this.service.findPunishmentsByIp(ipAddress).thenApply(this::parseList);
    }

    @Override
    public CompletableFuture<List<Punishment>> fetchNotRemoved(PunishmentType type) {
        return this.service.findPunishmentsNotRemoved(type == null ? null : type.name()).thenApply(this::parseList);
    }

}
