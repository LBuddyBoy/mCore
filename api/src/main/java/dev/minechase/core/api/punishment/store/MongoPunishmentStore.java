package dev.minechase.core.api.punishment.store;

import com.mongodb.client.model.Filters;
import dev.minechase.core.api.backend.player.MongoPlayerDocumentStore;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.punishment.packet.PunishmentUpdatePacket;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps punishments in Mongo.
 */
public class MongoPunishmentStore extends MongoPlayerDocumentStore<Punishment> implements PunishmentStore {

    public MongoPunishmentStore() {
        super("Punishments", Punishment::new, punishment -> List.of(new PunishmentUpdatePacket(punishment)));
    }

    @Override
    public void prepare() {
        super.prepare();
        this.collection().createIndex(new Document("targetIp", 1));
    }

    @Override
    public CompletableFuture<List<Punishment>> fetchByIp(String ipAddress) {
        return this.find(Filters.and(Filters.eq("targetIp", ipAddress), Filters.eq("ipRelated", true)));
    }

    @Override
    public CompletableFuture<List<Punishment>> fetchNotRemoved(PunishmentType type) {
        Bson notRemoved = Filters.eq("removedAt", Long.MAX_VALUE);

        return this.find(type == null ? notRemoved : Filters.and(notRemoved, Filters.eq("type", type.name())));
    }

}
