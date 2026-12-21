package dev.minechase.core.api.tag.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class KillTagDeletePacket extends ServerResponsePacket {

    private final KillTag tag;
    private final String executeServer;

    public KillTagDeletePacket(KillTag tag) {
        this.tag = tag;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        if (CoreAPI.getInstance().getKillTagHandler().isRemote()) {
            // This server doesn't own Mongo; let the backend save it and publish the packet.
            CoreAPI.getInstance().getKillTagHandler().pushDelete(this.tag);
            return;
        }

        CoreAPI.getInstance().getKillTagHandler().removeTag(this.tag);
        CoreAPI.getInstance().getKillTagHandler().deleteTag(this.tag);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getKillTagHandler().removeTag(this.tag);
    }

}
