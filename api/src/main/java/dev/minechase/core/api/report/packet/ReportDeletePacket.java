package dev.minechase.core.api.report.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.report.model.Report;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server that a report was deleted. Sent after Mongo has the change; it only updates caches.
 */
@AllArgsConstructor
@Getter
public class ReportDeletePacket implements Packet {

    private final Report report;

    @Override
    public void receive() {
        CoreAPI.getInstance().getReportHandler().receiveDelete(this.report);
    }

}
