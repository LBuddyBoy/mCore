package dev.minechase.core.api.grant.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.grant.model.Grant;
import lombok.AllArgsConstructor;

/**
 * Follows {@link GrantUpdatePacket} when the grant was removed or ran out.
 */
@AllArgsConstructor
public class GrantRemovePacket implements Packet {

    private final Grant grant;

    @Override
    public void receive() {
        CoreAPI.getInstance().getGrantHandler().onGrantRemoved(this.grant);
    }

}
