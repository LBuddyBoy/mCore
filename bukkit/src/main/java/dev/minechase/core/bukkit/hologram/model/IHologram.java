package dev.minechase.core.bukkit.hologram.model;

import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import net.minecraft.core.BlockPos;
import net.minecraft.network.ClientboundPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public interface IHologram {

    String getId();
    Location getLocation();
    List<HologramLine> getLines();
    boolean isAutoUpdating();
    long getAutoUpdateMillis();

    default double getLineOffset() {
        return 0.25D;
    }

    default void setLines(Player viewer, List<String> newLines) {
        List<HologramLine> lines = this.getLines();
        if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) return;

        for (HologramLine line : lines) {
            Queue<Packet<ClientGamePacketListener>> packets = line.getDespawnPackets();

            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), packets);
        }

        lines.clear();

        int index = 0;
        for (String newLine : newLines) {
            lines.add(new HologramLine(this, index++, newLine));
        }

        // the new lines are new entities, so they need create packets (update packets alone leave them invisible)
        this.spawnHologram(viewer);
    }

    default void setLines(List<String> newLines) {
        List<HologramLine> lines = this.getLines();

        for (Player viewer : getLocation().getWorld().getPlayers()) {
            if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) continue;

            for (HologramLine line : lines) {
                Queue<Packet<ClientGamePacketListener>> packets = line.getDespawnPackets();

                CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), packets);
            }
        }

        lines.clear();

        int index = 0;
        for (String newLine : newLines) {
            lines.add(new HologramLine(this, index++, newLine));
        }

        // the new lines are new entities, so they need create packets (update packets alone leave them invisible)
        for (Player viewer : getLocation().getWorld().getPlayers()) {
            this.spawnHologram(viewer);
        }

        this.save();
    }

    default boolean removeLine(int index) {
        List<HologramLine> lines = this.getLines();

        if (index < 0 || index >= lines.size()) {

            return false;
        }

        HologramLine toRemove = lines.get(index);
        Queue<Packet<ClientGamePacketListener>> packets = toRemove.getDespawnPackets();

        for (Player viewer : getLocation().getWorld().getPlayers()) {
            if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) continue;

            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), packets);
        }

        lines.remove(toRemove);

        int newIndex = 0;

        for (HologramLine line : this.getLines()) {
            line.setIndex(newIndex++);
        }

        this.updateHologram();
        this.save();

        return true;
    }

    default boolean setLine(int index, String text, Player viewer) {
        List<HologramLine> lines = this.getLines();

        if (index < 0 || index >= lines.size()) {

            return false;
        }

        lines.get(index).setText(text);
        this.updateHologram(viewer);
        this.save();
        return true;
    }


    default boolean setLine(int index, String text) {
        List<HologramLine> lines = this.getLines();

        if (index < 0 || index >= lines.size()) {

            return false;
        }

        lines.get(index).setText(text);
        this.updateHologram();
        this.save();
        return true;
    }

    default void addLine(String text) {
        List<HologramLine> lines = this.getLines();
        HologramLine line = new HologramLine(this, lines.size(), text);

        lines.add(line);
        this.updateHologram();

        for (Player player : getLocation().getWorld().getPlayers()) {
            if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(player.getEntityId())) continue;

            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(player.getUniqueId(), line.getCreatePackets(player));
        }

        this.save();
    }

    default void addLines(List<String> lines) {
        lines.forEach(this::addLine);
    }

    default void updateHologram(Player viewer) {
        if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) return;

        for (HologramLine line : this.getLines()) {
            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), line.getUpdatePackets(viewer));
        }
    }

    default void updateHologram() {
        for (Player viewer : getLocation().getWorld().getPlayers()) {
            if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) continue;

            for (HologramLine line : this.getLines()) {
                CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), line.getUpdatePackets(viewer));
            }
        }
    }

    default void spawnHologram(Player viewer) {
        if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) return;

        for (HologramLine line : this.getLines()) {
            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), line.getCreatePackets(viewer));
        }
    }

    default void spawnHologram() {
        Bukkit.getOnlinePlayers().forEach(this::spawnHologram);
    }

    default void despawnHologram(Player viewer) {
        if (CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(viewer.getEntityId())) return;

        for (HologramLine line : this.getLines()) {
            CorePlugin.getInstance().getHologramHandler().getSendTask().addPackets(viewer.getUniqueId(), line.getDespawnPackets());
        }
    }

    default void despawnHologram() {
        Bukkit.getOnlinePlayers().forEach(this::despawnHologram);
    }

    default void save() {

    }

    default void move(Location location) {
        this.despawnHologram();
        this.spawnHologram();

        save();
    }

    default void delete() {
        for (Player viewer : getLocation().getWorld().getPlayers()) {
            this.despawnHologram(viewer);
        }

        CorePlugin.getInstance().getHologramHandler().getHolograms().remove(this.getId());
    }

}