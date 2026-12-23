package dev.minechase.core.api.prefix.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.prefix.model.Prefix;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a prefix was deleted. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class PrefixDeletePacket implements Packet {

    private final Prefix prefix;

    @Override
    public void receive() {
        CoreAPI.getInstance().getPrefixHandler().receiveDelete(this.prefix);
    }

}
