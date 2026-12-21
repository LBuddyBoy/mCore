package dev.minechase.core.api.prefix.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.tag.model.Tag;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class PrefixDeletePacket extends ServerResponsePacket {

    private final Prefix prefix;
    private final String executeServer;

    public PrefixDeletePacket(Prefix prefix) {
        this.prefix = prefix;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        if (CoreAPI.getInstance().getPrefixHandler().isRemote()) {
            // This server doesn't own Mongo; let the backend save it and publish the packet.
            CoreAPI.getInstance().getPrefixHandler().pushDelete(this.prefix);
            return;
        }

        CoreAPI.getInstance().getPrefixHandler().removePrefix(this.prefix);
        CoreAPI.getInstance().getPrefixHandler().deletePrefix(this.prefix);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getPrefixHandler().removePrefix(this.prefix);
    }

}
