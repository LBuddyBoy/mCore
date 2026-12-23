package dev.minechase.core.api.tag.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.tag.model.KillTag;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a kill tag was deleted. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class KillTagDeletePacket implements Packet {

    private final KillTag tag;

    @Override
    public void receive() {
        CoreAPI.getInstance().getKillTagHandler().receiveDelete(this.tag);
    }

}
