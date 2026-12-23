package dev.minechase.core.api.sync.packet.website;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.sync.model.WebsiteSyncInformation;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a player was linked to a website account. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class WebsiteSyncInformationUpdatePacket implements Packet {

    private final WebsiteSyncInformation information;

    @Override
    public void receive() {
        CoreAPI.getInstance().getWebsiteSyncHandler().receiveLink(this.information);
    }

}
