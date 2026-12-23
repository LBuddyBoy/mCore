package dev.minechase.core.api.season.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.season.model.SeasonWrapped;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Tells every server about a changed SeasonWrapped. The stores send {@link #saved}, which only updates caches.
 * <p>
 * Sending one made with the public constructor also saves it first, because other plugins may save this way.
 * Use {@code pushUpdate} on the handler instead: it reports whether the save worked.
 */
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public class SeasonWrappedUpdatePacket extends ServerResponsePacket {

    private final SeasonWrapped seasonWrapped;
    private final String executeServer;

    public SeasonWrappedUpdatePacket(SeasonWrapped seasonWrapped) {
        this(seasonWrapped, CoreAPI.getInstance().getServerName());
    }

    /**
     * For a value that is already saved.
     */
    public static SeasonWrappedUpdatePacket saved(SeasonWrapped seasonWrapped) {
        return new SeasonWrappedUpdatePacket(seasonWrapped, null);
    }

    @Override
    public void onReceiveExecuteServer() {
        CoreAPI.getInstance().getSeasonWrappedHandler().receiveUpdate(this.seasonWrapped);
        CoreAPI.getInstance().getSeasonWrappedHandler().save(this.seasonWrapped, true);
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getSeasonWrappedHandler().receiveUpdate(this.seasonWrapped);
    }

}
