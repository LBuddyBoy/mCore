package dev.minechase.core.api.rank.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.rank.model.Rank;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a rank was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class RankUpdatePacket implements Packet {

    private final Rank rank;

    @Override
    public void receive() {
        CoreAPI.getInstance().getRankHandler().receiveUpdate(this.rank);
    }

}
