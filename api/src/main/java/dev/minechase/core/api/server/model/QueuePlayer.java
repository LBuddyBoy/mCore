package dev.minechase.core.api.server.model;

import dev.minechase.core.api.CoreAPI;
import dev.lbuddyboy.commons.api.util.Documented;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.bson.Document;

import java.util.UUID;

@AllArgsConstructor
@Getter
public class QueuePlayer extends Documented {

    private final UUID playerUUID;
    private final String playerName;
    private String queueName;
    private int priority;
    @Setter private long offlineAt, offlineDuration;

    @Setter private int position;

    public QueuePlayer(Document document) {
        this.playerUUID = this.deserializeUUID(document.getString("playerUUID"));
        this.playerName = document.getString("playerName");
        this.queueName = document.getString("queueName");
        this.priority = document.getInteger("priority");
        this.offlineAt = document.get("offlineAt", 0L);
        this.offlineDuration = document.get("offlineDuration", 0L);
        this.position = document.getInteger("position");
    }

    @Override
    public Document toDocument() {
        return new Document()
                .append("playerUUID", this.serializeUUID(this.playerUUID))
                .append("playerName", this.playerName)
                .append("position", this.position)
                .append("queueName", this.queueName)
                .append("offlineAt", this.offlineAt)
                .append("offlineDuration", this.offlineDuration)
                .append("priority", this.priority);
    }

    public boolean isOnline() {
        return this.offlineAt <= 0;
    }

    public boolean isOffline() {
        return !isOnline();
    }

    public CoreServer getServer() {
        return CoreAPI.getInstance().getServerHandler().getServer(this.queueName);
    }

}
