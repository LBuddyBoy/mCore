package dev.minechase.core.api.user.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.BackendJson;
import lombok.Getter;
import org.bson.Document;

/**
 * Sent after a user was saved, so servers that have the player in memory take over the changes. Doesn't save anything:
 * call {@link dev.minechase.core.api.user.model.User#save()} to change a user.
 */
@Getter
public class UserUpdatePacket implements Packet {

    private final String json;

    public UserUpdatePacket(Document savedUser) {
        this.json = BackendJson.toJson(savedUser);
    }

    @Override
    public void receive() {
        CoreAPI.getInstance().getUserHandler().applySaved(BackendJson.parse(this.json));
    }

}
