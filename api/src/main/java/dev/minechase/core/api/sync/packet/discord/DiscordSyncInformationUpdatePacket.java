package dev.minechase.core.api.sync.packet.discord;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.sync.model.SyncInformation;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a player was linked to a Discord account. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class DiscordSyncInformationUpdatePacket implements Packet {

    private final SyncInformation information;

    @Override
    public void receive() {
        CoreAPI.getInstance().getDiscordSyncHandler().receiveLink(this.information);
    }

}
