package dev.minechase.core.api.grant.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.grant.model.Grant;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a grant was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class GrantUpdatePacket implements Packet {

    private final Grant grant;

    @Override
    public void receive() {
        CoreAPI.getInstance().getGrantHandler().receiveUpdate(this.grant);
    }

}
