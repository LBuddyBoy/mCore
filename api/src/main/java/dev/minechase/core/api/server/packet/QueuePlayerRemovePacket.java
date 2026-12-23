package dev.minechase.core.api.server.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.server.model.QueuePlayer;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a player left a queue. Sent after Redis has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class QueuePlayerRemovePacket implements Packet {

    private final QueuePlayer player;

    @Override
    public void receive() {
        if (CoreAPI.getInstance().getServerHandler() == null) return;

        CoreAPI.getInstance().getServerHandler().removeQueuePlayer(this.player);
    }

}
