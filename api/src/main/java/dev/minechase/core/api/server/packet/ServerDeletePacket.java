package dev.minechase.core.api.server.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.server.model.CoreServer;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a server was deleted. Sent after the store has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class ServerDeletePacket implements Packet {

    private final CoreServer server;

    @Override
    public void receive() {
        if (CoreAPI.getInstance().getServerHandler() == null) return;

        CoreAPI.getInstance().getServerHandler().unregisterServer(this.server);
    }

}
