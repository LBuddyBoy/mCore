package dev.minechase.core.api.server.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.server.model.ServerHeartbeat;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a server is running and who is on it.
 */
@AllArgsConstructor
@Getter
public class ServerHeartbeatPacket implements Packet {

    private final ServerHeartbeat heartbeat;

    @Override
    public void receive() {
        if (CoreAPI.getInstance().getServerHandler() == null) return;

        CoreAPI.getInstance().getServerHandler().receiveHeartbeat(this.heartbeat);
    }

}
