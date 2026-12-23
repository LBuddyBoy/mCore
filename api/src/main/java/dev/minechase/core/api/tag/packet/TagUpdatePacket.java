package dev.minechase.core.api.tag.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.tag.model.Tag;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a tag was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class TagUpdatePacket implements Packet {

    private final Tag tag;

    @Override
    public void receive() {
        CoreAPI.getInstance().getTagHandler().receiveUpdate(this.tag);
    }

}
