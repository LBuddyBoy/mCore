package dev.minechase.core.api.user.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.user.model.User;
import lombok.Getter;
import org.bson.Document;

import java.util.UUID;

@Getter
public class UserUpdatePacket implements Packet {

    private final UUID playerUUID;
    private final String json;
    private final String executeServer;

    public UserUpdatePacket(User user) {
        this.playerUUID = user.getUniqueId();
        this.json = user.toDocument().toJson();
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    /**
     * Backends save the user themselves when sending, instead of waiting for Redis to deliver the packet back.
     */
    @Override
    public void send() {
        if (!CoreAPI.getInstance().isProxy()) {
            CoreAPI.POOL.execute(() -> {
                try {
                    this.persist();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

        Packet.super.send();
    }

    @Override
    public void receive() {
        // Backends saved the user in send(); only the proxy keeps a copy.
        if (!CoreAPI.getInstance().isProxy()) return;

        Document document = Document.parse(this.json);

        if (document == null) {
            return;
        }

        CoreAPI.getInstance().getUserHandler().getUsers().put(this.playerUUID, new User(document));
    }

    /**
     * Writes the user to the Redis user cache (if it holds them) and to Mongo. Blocking.
     */
    public void persist() {
        if (CoreAPI.getInstance().getUserHandler().getCache().exists(this.playerUUID)) {
            CoreAPI.getInstance().getUserHandler().getCache().save(this.playerUUID, this.json);
        }

        Document document = Document.parse(this.json);

        if (document == null) {
            return;
        }

        CoreAPI.getInstance().getUserHandler().saveUser(new User(document));
    }

}
