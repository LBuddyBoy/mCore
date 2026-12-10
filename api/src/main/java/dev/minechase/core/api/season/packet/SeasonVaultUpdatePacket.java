package dev.minechase.core.api.season.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.season.model.SeasonVault;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class SeasonVaultUpdatePacket extends ServerResponsePacket {

    private final SeasonVault seasonVault;
    private final String executeServer;

    public SeasonVaultUpdatePacket(SeasonVault seasonVault) {
        this.seasonVault = seasonVault;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        CoreAPI.getInstance().getSeasonVaultHandler().update(this.seasonVault.getOwnerUUID(), this.seasonVault.getServerName(), this.seasonVault);
        CoreAPI.getInstance().getSeasonVaultHandler().save(this.seasonVault, true);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getSeasonVaultHandler().update(this.seasonVault.getOwnerUUID(), this.seasonVault.getServerName(), this.seasonVault);
    }

}
