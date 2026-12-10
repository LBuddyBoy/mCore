package dev.minechase.core.api.season.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.season.model.SeasonWrapped;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class SeasonWrappedUpdatePacket extends ServerResponsePacket {

    private final SeasonWrapped seasonWrapped;
    private final String executeServer;

    public SeasonWrappedUpdatePacket(SeasonWrapped seasonWrapped) {
        this.seasonWrapped = seasonWrapped;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        CoreAPI.getInstance().getSeasonWrappedHandler().update(this.seasonWrapped.getOwnerUUID(), this.seasonWrapped.getId(), this.seasonWrapped);
        CoreAPI.getInstance().getSeasonWrappedHandler().save(this.seasonWrapped, true);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getSeasonWrappedHandler().update(this.seasonWrapped.getOwnerUUID(), this.seasonWrapped.getId(), this.seasonWrapped);
    }

}
