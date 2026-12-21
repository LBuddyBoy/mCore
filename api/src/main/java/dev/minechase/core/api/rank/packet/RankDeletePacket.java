package dev.minechase.core.api.rank.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.rank.model.Rank;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RankDeletePacket extends ServerResponsePacket {

    private final Rank rank;
    private final String executeServer;

    public RankDeletePacket(Rank rank) {
        this.rank = rank;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        RankHandler rankHandler = CoreAPI.getInstance().getRankHandler();

        if (rankHandler.isRemote()) {
            // This server doesn't own Mongo; let the backend delete it and publish the packet.
            rankHandler.pushDelete(this.rank);
            return;
        }

        rankHandler.removeRank(this.rank);
        rankHandler.deleteRank(this.rank);
        rankHandler.removeGrantsOfDeletedRanks();
    }

    @Override
    public void onReceiveOtherServer() {
        CoreAPI.getInstance().getRankHandler().removeRank(this.rank);
    }

}
