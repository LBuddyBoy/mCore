package dev.minechase.core.api.server.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.server.model.QueuePlayer;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a player joined a queue or changed in it. Sent after Redis has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class QueuePlayerUpdatePacket implements Packet {

    private final QueuePlayer player;

    @Override
    public void receive() {
        if (CoreAPI.getInstance().getServerHandler() == null) return;

        CoreAPI.getInstance().getServerHandler().updateQueuePlayer(this.player);
    }

}
