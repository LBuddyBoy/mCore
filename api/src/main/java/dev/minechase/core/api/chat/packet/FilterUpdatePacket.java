package dev.minechase.core.api.chat.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * Tells every server that the chat filter was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class FilterUpdatePacket implements Packet {

    private final List<String> filter;

    @Override
    public void receive() {
        CoreAPI.getInstance().getChatHandler().updateFilter(this.filter);
    }

}
