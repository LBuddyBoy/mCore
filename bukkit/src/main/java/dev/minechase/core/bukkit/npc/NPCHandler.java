package dev.minechase.core.bukkit.npc;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.lbuddyboy.commons.util.Config;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.listener.NPCListener;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.model.INPC;
import dev.minechase.core.bukkit.npc.skin.NPCSkinPresets;
import dev.minechase.core.bukkit.npc.task.NPCTrackerTask;
import dev.minechase.core.bukkit.util.packet.PacketSendTask;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class NPCHandler implements IModule {

    private final Map<String, INPC> npcs;
    private final Map<Integer, INPC> npcById;
    private final File directory;
    private final PacketSendTask sendTask;
    private final NPCSkinPresets skinPresets;
    private NPCTrackerTask trackerTask;

    public NPCHandler() {
        this.npcs = new ConcurrentHashMap<>();
        this.npcById = new ConcurrentHashMap<>();
        this.directory = new File(CorePlugin.getInstance().getDataFolder(), "npcs");
        this.sendTask = new PacketSendTask();
        this.skinPresets = new NPCSkinPresets();

        if (!this.directory.exists()) this.directory.mkdir();
    }

    @Override
    public void load() {
        CorePlugin.getInstance().getServer().getPluginManager().registerEvents(new NPCListener(), CorePlugin.getInstance());

        for (String fileName : this.directory.list()) {
            fileName = fileName.replaceAll(".yml", "");
            Config config = new Config(CorePlugin.getInstance(), fileName, this.directory);
            CustomNPC npc = new CustomNPC(config);
            World world = Bukkit.getWorld(npc.getWorld());

            this.npcs.put(fileName, npc);

            if (world != null) npc.spawnNPC();
        }

        this.trackerTask = new NPCTrackerTask();
        this.trackerTask.runTaskTimer(CorePlugin.getInstance(), 20L, 2L);
    }

    @Override
    public void unload() {
        if (this.trackerTask != null) this.trackerTask.cancel();
        this.npcs.values().stream().filter(INPC::isSpawned).forEach(INPC::despawnNPC);
    }

}