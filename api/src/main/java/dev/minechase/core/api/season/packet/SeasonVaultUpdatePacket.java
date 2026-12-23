package dev.minechase.core.api.season.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.season.model.SeasonVault;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server about a changed SeasonVault. The stores send {@link #saved}, which only updates caches.
 * <p>
 * Sending one made with the public constructor also saves it first, because other plugins may save this way.
 * Use {@code pushUpdate} on the handler instead: it reports whether the save worked.
 */
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public class SeasonVaultUpdatePacket extends ServerResponsePacket {

    private final SeasonVault seasonVault;
    private final String executeServer;

    public SeasonVaultUpdatePacket(SeasonVault seasonVault) {
        this(seasonVault, CoreAPI.getInstance().getServerName());
    }

    /**
     * For a value that is already saved.
     */
    public static SeasonVaultUpdatePacket saved(SeasonVault seasonVault) {
        return new SeasonVaultUpdatePacket(seasonVault, null);
    }

    @Override
    public void onReceiveExecuteServer() {
        CoreAPI.getInstance().getSeasonVaultHandler().receiveUpdate(this.seasonVault);
        CoreAPI.getInstance().getSeasonVaultHandler().save(this.seasonVault, true);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getSeasonVaultHandler().receiveUpdate(this.seasonVault);
    }

}
