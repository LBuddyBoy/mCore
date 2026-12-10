package dev.minechase.core.bukkit.reclaim;

import dev.lbuddyboy.commons.util.Config;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.bukkit.CorePlugin;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Data
public class Reclaim {

    private String key;
    private UUID rankId;
    private List<String> commands = new ArrayList<>();

    public Reclaim(String key) throws NullPointerException {
        Config config = CorePlugin.getInstance().getReclaimHandler().getConfig();
        Rank rank = CorePlugin.getInstance().getRankHandler().getRank(config.getString("reclaims." + key + ".rank"));

        if (rank == null) throw new NullPointerException("[Reclaim Handler] Rank name cannot be null");

        this.key = key;
        this.rankId = rank.getId();
        this.commands.addAll(config.getStringList("reclaims." + key + ".commands"));
    }

    public void save() {
        Config config = CorePlugin.getInstance().getReclaimHandler().getConfig();
        Rank rank = CorePlugin.getInstance().getRankHandler().getRankById(this.rankId);

        if (rank == null) throw new NullPointerException("[Reclaim Handler] Rank name cannot be null");

        config.set("reclaims." + this.key + ".rank", rank.getName());
        config.set("reclaims." + this.key + ".commands", this.commands);

        config.save();
    }

    public void delete() {
        Config config = CorePlugin.getInstance().getReclaimHandler().getConfig();
        config.set("reclaims", null);
        config.save();

        CorePlugin.getInstance().getReclaimHandler().getReclaims().values().forEach(Reclaim::save);
    }

}
