package dev.minechase.core.bukkit.npc.model;

import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.hologram.model.HologramLine;
import dev.minechase.core.bukkit.hologram.model.MemoryHologram;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Hologram above an NPC. Unlike normal holograms it is only shown to the players the NPC is shown to
 * (see the NPC tracker), so it appears and disappears together with the NPC.
 */
public class NPCHologram extends MemoryHologram {

    public static double HOLOGRAM_OFFSET = 0.25D;
    protected INPC npc;

    public NPCHologram(INPC npc) {
        super("npc_" + npc.getName(), npc.getHologramLocation(), npc.getHologramLines());

        this.npc = npc;

        // MemoryHologram spawns new holograms for the whole world; undo that; the tracker shows it to the npc's viewers
        for (Player player : this.getLocation().getWorld().getPlayers()) {
            this.despawnHologram(player);
        }
    }

    public INPC getNpc() {
        return this.npc;
    }

    @Override
    public void spawnHologram() {
        this.npc.getViewers().forEach(this::spawnHologram);
    }

    @Override
    public void addLine(String text) {
        List<HologramLine> lines = this.getLines();
        HologramLine line = new HologramLine(this, lines.size(), text);

        lines.add(line);

        for (Player viewer : this.npc.getViewers()) {
            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), line.getCreatePackets(viewer));
        }

        this.save();
    }

    @Override
    public void setLines(List<String> newLines) {
        this.despawnHologram();
        this.getLines().clear();

        int index = 0;
        for (String text : newLines) {
            this.getLines().add(new HologramLine(this, index++, text));
        }

        this.spawnHologram();
        this.save();
    }

    @Override
    public void save() {
        if (!(this.npc instanceof CustomNPC customNPC)) {
            return;
        }

        customNPC.save();
    }
}
