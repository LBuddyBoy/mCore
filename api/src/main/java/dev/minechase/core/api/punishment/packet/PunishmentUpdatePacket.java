package dev.minechase.core.api.punishment.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.punishment.model.Punishment;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a punishment was saved. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class PunishmentUpdatePacket implements Packet {

    private final Punishment punishment;

    @Override
    public void receive() {
        CoreAPI.getInstance().getPunishmentHandler().receiveUpdate(this.punishment);
    }

}
