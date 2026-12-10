package dev.minechase.core.api.tag.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class KillTagUpdatePacket extends ServerResponsePacket {

    private final KillTag tag;
    private final String executeServer;

    public KillTagUpdatePacket(KillTag tag) {
        this.tag = tag;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        CoreAPI.getInstance().getKillTagHandler().updateTag(this.tag);
        CoreAPI.getInstance().getKillTagHandler().saveTag(this.tag);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getKillTagHandler().updateTag(this.tag);
    }

}
