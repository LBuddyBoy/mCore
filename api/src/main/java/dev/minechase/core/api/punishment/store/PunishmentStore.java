package dev.minechase.core.api.punishment.store;

import dev.minechase.core.api.backend.player.PlayerDocumentStore;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface PunishmentStore extends PlayerDocumentStore<Punishment> {

    /**
     * @return every IP punishment given to an IP, including what has run out or was removed
     */
    CompletableFuture<List<Punishment>> fetchByIp(String ipAddress);

    /**
     * @param type null for every type
     * @return every player's punishments that weren't removed. Some may have run out without anyone noticing yet.
     */
    CompletableFuture<List<Punishment>> fetchNotRemoved(PunishmentType type);

}
