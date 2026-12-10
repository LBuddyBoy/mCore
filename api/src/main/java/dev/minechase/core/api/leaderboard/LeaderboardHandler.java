package dev.minechase.core.api.leaderboard;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.leaderboard.model.ILeaderboard;
import dev.minechase.core.api.leaderboard.model.ILeaderboardHolder;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public class LeaderboardHandler implements IModule {

    private final Map<String, ILeaderboardHolder> holders;
    private final Map<String, ILeaderboard<?, ?>> leaderboards;

    public LeaderboardHandler() {
        this.holders = new HashMap<>();
        this.leaderboards = new HashMap<>();
    }

    @Override
    public void load() {

    }

    @Override
    public void unload() {

    }

    public void registerHolder(ILeaderboardHolder holder) {
        this.holders.put(holder.getId(), holder);
    }

    public void registerLeaderboard(ILeaderboard<?, ?> leaderboard) {
        this.leaderboards.put(leaderboard.getId(), leaderboard);
    }

}
