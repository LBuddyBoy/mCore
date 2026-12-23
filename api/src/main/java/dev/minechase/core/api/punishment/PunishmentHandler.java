package dev.minechase.core.api.punishment;

import com.google.gson.reflect.TypeToken;
import dev.minechase.core.api.api.IExpirable;
import dev.minechase.core.api.backend.player.PlayerDocumentHandler;
import dev.minechase.core.api.backend.player.PlayerModelCache;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentProof;
import dev.minechase.core.api.punishment.model.PunishmentSnapshot;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.punishment.store.MongoPunishmentStore;
import dev.minechase.core.api.punishment.store.PunishmentStore;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class PunishmentHandler extends PlayerDocumentHandler<Punishment, PunishmentStore> {

    public static final TypeToken<List<PunishmentProof>> PROOF = new TypeToken<>() {};

    private final PlayerModelCache<String, Punishment> byIp;

    public PunishmentHandler() {
        this(new MongoPunishmentStore());
    }

    public PunishmentHandler(PunishmentStore store) {
        super("punishments", store, Punishment::new);
        this.byIp = new PlayerModelCache<>(store::fetchByIp);
    }

    public CompletableFuture<List<Punishment>> getPunishments(UUID targetUUID) {
        return this.find(targetUUID);
    }

    public CompletableFuture<List<Punishment>> getPunishmentsByType(UUID targetUUID, PunishmentType type) {
        return this.getPunishments(targetUUID).thenApplyAsync((punishments) -> punishments.stream().filter(punishment -> punishment.getType() == type).toList());
    }

    public CompletableFuture<List<Punishment>> getActivePunishments(UUID targetUUID) {
        return this.getPunishments(targetUUID).thenApplyAsync((punishments) -> punishments.stream().filter(IExpirable::isActive).toList());
    }

    public CompletableFuture<List<Punishment>> getActivePunishmentsByType(UUID targetUUID, PunishmentType type) {
        return this.getPunishments(targetUUID).thenApplyAsync((punishments) -> punishments.stream().filter(punishment -> punishment.isActive() && punishment.getType() == type).toList());
    }

    /**
     * Loads every player's active punishments, without keeping them in memory.
     *
     * @param type null for every type
     */
    public CompletableFuture<List<Punishment>> fetchAllActivePunishments(PunishmentType type) {
        return this.getStore().fetchNotRemoved(type).thenApply(punishments -> punishments.stream().filter(IExpirable::isActive).toList());
    }

    /**
     * @return the IP punishments given to an IP, whoever they were for
     */
    public CompletableFuture<List<Punishment>> getIpPunishments(String ipAddress) {
        return ipAddress == null ? CompletableFuture.completedFuture(List.of()) : this.byIp.get(ipAddress).thenApplyAsync(this::checkExpiry);
    }

    /**
     * Finds a player's own punishments, and the IP punishments given to their IP. Kept in memory, so this can be used
     * for every chat message.
     *
     * @param ipAddress the player's IP, or null if it isn't known
     */
    public CompletableFuture<List<PunishmentSnapshot>> getSnapshotsRelating(UUID targetUUID, String ipAddress) {
        return this.getPunishments(targetUUID).thenCombine(this.getIpPunishments(ipAddress), (own, byIp) -> Stream.concat(
                own.stream().map(punishment -> new PunishmentSnapshot(punishment, false)),
                byIp.stream().filter(punishment -> !punishment.getTargetUUID().equals(targetUUID)).map(punishment -> new PunishmentSnapshot(punishment, true))
        ).toList());
    }

    @Override
    public void receiveUpdate(Punishment punishment) {
        super.receiveUpdate(punishment);

        if (punishment.isIpRelated() && punishment.getTargetIp() != null) this.byIp.update(punishment.getTargetIp(), punishment);
    }

    /**
     * Nothing to refresh: chat and logins look punishments up each time.
     */
    @Override
    protected void onUpdated(UUID playerUUID) {

    }

}
