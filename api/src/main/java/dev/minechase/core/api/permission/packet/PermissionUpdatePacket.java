package dev.minechase.core.api.permission.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.ScopedPermission;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a player's permission was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class PermissionUpdatePacket implements Packet {

    private final ScopedPermission permission;

    @Override
    public void receive() {
        CoreAPI.getInstance().getPermissionHandler().receiveUpdate(this.permission);
    }

}
