package dev.minechase.core.bukkit.reclaim;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.lbuddyboy.commons.util.Config;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.bukkit.CorePlugin;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public class ReclaimHandler implements IModule {

    private final Map<Rank, Reclaim> reclaims;
    private Config config;

    public ReclaimHandler() {
        this.reclaims = new HashMap<>();
    }

    @Override
    public void load() {
        reload();
    }

    @Override
    public void unload() {

    }

    @Override
    public void reload() {
        this.reclaims.clear();
        this.config = new Config(CorePlugin.getInstance(), "reclaims");

        for (String key : this.config.getConfigurationSection("reclaims").getKeys(false)) {
            try {
                Reclaim reclaim = new Reclaim(key);

                this.reclaims.put(CorePlugin.getInstance().getRankHandler().getRanks().get(reclaim.getRankId()), reclaim);
            } catch (NullPointerException e) {
                e.printStackTrace();
            }
        }
    }
}
