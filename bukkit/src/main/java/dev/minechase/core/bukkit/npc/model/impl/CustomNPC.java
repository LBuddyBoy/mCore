package dev.minechase.core.bukkit.npc.model.impl;

import com.google.common.base.Preconditions;
import dev.lbuddyboy.commons.CommonsPlugin;
import dev.lbuddyboy.commons.nametag.model.NameVisibility;
import dev.lbuddyboy.commons.nametag.model.Nametag;
import dev.lbuddyboy.commons.nametag.packet.NametagPacket;
import dev.lbuddyboy.commons.util.Config;
import dev.lbuddyboy.commons.util.Coordinate;
import dev.lbuddyboy.commons.util.ItemUtils;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.hologram.model.HologramLine;
import dev.minechase.core.bukkit.npc.model.INPC;
import dev.minechase.core.bukkit.npc.model.NPCEntity;
import dev.minechase.core.bukkit.npc.model.NPCHologram;
import lombok.Getter;
import lombok.SneakyThrows;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static dev.minechase.core.bukkit.npc.model.NPCHologram.HOLOGRAM_OFFSET;

@Getter
public class CustomNPC implements INPC {

    private final Config config;
    private final UUID uniqueId;
    private final String name;
    private String skinTexture, skinSignature;
    private String world;
    private Coordinate coordinate;
    private String rightClickCommand = "";

    private Location spawnLocation;
    private ItemStack[] equipment = new ItemStack[4];
    private ItemStack[] heldItems = new ItemStack[2];

    protected NPCHologram hologram;
    protected NPCEntity entity;
    protected boolean spawned = false;
    protected NametagPacket nametagPacket;

    public CustomNPC(String name, Location spawnLocation) {
        this.config = new Config(CorePlugin.getInstance(), name, CorePlugin.getInstance().getNpcHandler().getDirectory());
        this.uniqueId = UUID.randomUUID();
        this.name = name;
        this.skinTexture = "eyJ0aW1lc3RhbXAiOjE1ODc4MjU0NzgwNDcsInByb2ZpbGVJZCI6ImUzYjQ0NWM4NDdmNTQ4ZmI4YzhmYTNmMWY3ZWZiYThlIiwicHJvZmlsZU5hbWUiOiJNaW5pRGlnZ2VyVGVzdCIsInNpZ25hdHVyZVJlcXVpcmVkIjp0cnVlLCJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvY2E1ODg4YWEyZDdlMTk5MTczYmEzN2NhNzVjNjhkZTdkN2Y4NjJiMzRhMTNiZTMyNDViZTQ0N2UyZjIyYjI3ZSJ9fX0=";
        this.skinSignature = "Yt6VmTAUTbpfGQoFneECtoYcbu7jcARAwZu2LYWv3Yf1MJGXv6Bi3i7Pl9P8y1ShB7V1Q2HyA1bce502x1naOKJPzzMJ0jKZfEAKXnzaFop9t9hXzgOq7PaIAM6fsapymYhkkulRIxnJdMrMb2PLRYfo9qiBJG+IEbdj8MTSvWJO10xm7GtpSMmA2Xd0vg5205hsj0OxSdgxf1uuWPyRaXpPZYDUU05/faRixDKti86hlkBs/v0rttU65r1UghkftfjK0sJoPpk9hABvkw4OjXVFb63wcb27KPhIiSHZzTooSxjGNDniauCsF8Je+fhhMebpXeba1R2lZPLhkHwazNgZmTCKbV1M/a8BDHN24HH9okJpQOR9SPCPOJrNbK+LTPsrR06agj+H/yvYq0ZMJTF6IE6C3KJqntPJF1NQvJM0/YegPPtzpbT/7O1cd4JBCVmguhadOFYvrxqCKHcmaYdkyMJtnGub/5sCjJAG7fZadACftwLnmdBZoQRcNKQMubpdUjuzF8g6C03MiZkeNBUgqkfVjXi7DqpmB0ZvTttp34vy7EIBCo3Hfj15779nGs8SoTw9V2zZc+LgiVPjWF6tffjWkgzLq8K2Cndu6RDlWGJWmrztN/X9lIiLdn8GEfSSGY983n0C91x8mkpOKSfAWPnSZd7NuHU5GaoMvyE=";
        this.world = spawnLocation.getWorld().getName();
        this.coordinate = new Coordinate(spawnLocation);

        CorePlugin.getInstance().getNpcHandler().getNpcs().put(name, this);

        this.save();
        this.spawnNPC();
    }

    public CustomNPC(Config config) {
        this.config = config;
        this.uniqueId = UUID.fromString(config.getString("uniqueId"));
        this.name = config.getFileName().replaceAll(".yml", "");
        this.skinTexture = config.getString("skinTexture", "eyJ0aW1lc3RhbXAiOjE1ODc4MjU0NzgwNDcsInByb2ZpbGVJZCI6ImUzYjQ0NWM4NDdmNTQ4ZmI4YzhmYTNmMWY3ZWZiYThlIiwicHJvZmlsZU5hbWUiOiJNaW5pRGlnZ2VyVGVzdCIsInNpZ25hdHVyZVJlcXVpcmVkIjp0cnVlLCJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvY2E1ODg4YWEyZDdlMTk5MTczYmEzN2NhNzVjNjhkZTdkN2Y4NjJiMzRhMTNiZTMyNDViZTQ0N2UyZjIyYjI3ZSJ9fX0=");
        this.skinSignature = config.getString("skinSignature", "Yt6VmTAUTbpfGQoFneECtoYcbu7jcARAwZu2LYWv3Yf1MJGXv6Bi3i7Pl9P8y1ShB7V1Q2HyA1bce502x1naOKJPzzMJ0jKZfEAKXnzaFop9t9hXzgOq7PaIAM6fsapymYhkkulRIxnJdMrMb2PLRYfo9qiBJG+IEbdj8MTSvWJO10xm7GtpSMmA2Xd0vg5205hsj0OxSdgxf1uuWPyRaXpPZYDUU05/faRixDKti86hlkBs/v0rttU65r1UghkftfjK0sJoPpk9hABvkw4OjXVFb63wcb27KPhIiSHZzTooSxjGNDniauCsF8Je+fhhMebpXeba1R2lZPLhkHwazNgZmTCKbV1M/a8BDHN24HH9okJpQOR9SPCPOJrNbK+LTPsrR06agj+H/yvYq0ZMJTF6IE6C3KJqntPJF1NQvJM0/YegPPtzpbT/7O1cd4JBCVmguhadOFYvrxqCKHcmaYdkyMJtnGub/5sCjJAG7fZadACftwLnmdBZoQRcNKQMubpdUjuzF8g6C03MiZkeNBUgqkfVjXi7DqpmB0ZvTttp34vy7EIBCo3Hfj15779nGs8SoTw9V2zZc+LgiVPjWF6tffjWkgzLq8K2Cndu6RDlWGJWmrztN/X9lIiLdn8GEfSSGY983n0C91x8mkpOKSfAWPnSZd7NuHU5GaoMvyE=");
        this.world = config.getString("world");
        this.coordinate = new Coordinate(config.getString("coordinate"));
        this.rightClickCommand = config.getString("rightClickCommand");

        if (this.config.contains("equipment")) this.equipment = ItemUtils.itemStackArrayFromBase64(this.config.getString("equipment"));
        if (this.config.contains("heldItems")) this.heldItems = ItemUtils.itemStackArrayFromBase64(this.config.getString("heldItems"));
    }

    public void save() {
        this.config.set("uniqueId", this.uniqueId.toString());
        this.config.set("skinTexture", this.skinTexture);
        this.config.set("skinSignature", this.skinSignature);
        this.config.set("world", this.world);
        this.config.set("coordinate", this.coordinate.toString());
        this.config.set("rightClickCommand", this.rightClickCommand);
        this.config.set("equipment", ItemUtils.itemStackArrayToBase64(this.equipment));
        this.config.set("heldItems", ItemUtils.itemStackArrayToBase64(this.heldItems));
        this.config.set("hologramLines", this.hologram == null ? Arrays.asList(this.name) : this.hologram.getLines().stream().map(HologramLine::getText).toList());
        this.config.save();
    }

    public Entity getNMSEntity() {
        return this.entity;
    }

    @Override
    public List<String> getHologramLines() {
        return this.config.getStringList("hologramLines");
    }

    public void teleport(Location location) {
        this.world = location.getWorld().getName();
        this.coordinate = new Coordinate(location);
        this.spawnLocation = location.clone();
        this.hologram.move(new Location(
                location.getWorld(),
                location.getX(),
                location.getY() - HOLOGRAM_OFFSET,
                location.getZ()
        ));

        this.updateNPC();
        this.save();
    }

    public void updateArmor(int index, ItemStack stack) {
        if (index < 0 || index > 3) return;

        this.equipment[index] = stack;

        this.updateNPC();
        this.save();
    }

    public void updateHeldItem(int index, ItemStack stack) {
        if (index < 0 || index > 1) return;

        this.heldItems[index] = stack;

        this.updateNPC();
        this.save();
    }

    @Override
    public int getId() {
        return this.entity.getId();
    }

    @SneakyThrows
    @Override
    public void spawnNPC() {
        if (spawned) return;

        Preconditions.checkNotNull(this.getSpawnLocation().getWorld(), "Couldn't spawn NPC, couldn't find spawnLocation world.");

        this.spawned = true;
        this.entity = new NPCEntity(this);
        this.hologram = new NPCHologram(this);
        this.nametagPacket = new NametagPacket(this.entity.getBukkitEntity());

        this.showNPC();

        CorePlugin.getInstance().getNpcHandler().getNpcById().put(this.entity.getId(), this);
    }

    @Override
    public void showNPC(Player viewer) {
        CorePlugin.getInstance().getNpcHandler().getSendTask().addPackets(
                viewer.getUniqueId(),
                this.entity.getCreatePackets(viewer)
        );
        CorePlugin.getInstance().getNpcHandler().getSendTask().addPackets(
                viewer.getUniqueId(),
                this.entity.getUpdatePackets(viewer)
        );

        Nametag nametag = CommonsPlugin.getInstance().getNameTagHandler().getNametags().get(viewer.getUniqueId());

        nametag.getPacket().create("npc_hide_name", "", "", "", false, NameVisibility.NEVER);
        nametag.getPacket().addToTeam(this.entity.getBukkitEntity(), "npc_hide_name");
    }

    @Override
    public void hideNPC(Player viewer) {
        CorePlugin.getInstance().getNpcHandler().getSendTask().addPackets(
                viewer.getUniqueId(),
                this.entity.getRemovePackets()
        );
    }

    @Override
    public NPCHologram getHologram() {
        return this.hologram;
    }

    @Override
    public List<Player> getViewers() {
        return this.getSpawnLocation().getWorld().getPlayers().stream().filter(player -> !CorePlugin.getInstance().getNpcHandler().getNpcById().containsKey(player.getEntityId())).toList();
    }

    public void setSkin(String skinTexture, String skinSignature) {
        this.skinTexture = skinTexture;
        this.skinSignature = skinSignature;

        this.hideNPC();
        this.save();

        Tasks.runAsyncLater(this::showNPC, 2);
    }

    public void setRightClickCommand(String rightClickCommand) {
        this.rightClickCommand = rightClickCommand;

        this.save();
    }

    @Override
    public void updateNPC(Player viewer) {
        CorePlugin.getInstance().getNpcHandler().getSendTask().addPackets(
                viewer.getUniqueId(),
                this.entity.getUpdatePackets(viewer)
        );
    }

    @Override
    public void despawnNPC() {
        this.spawned = false;

        for (Player player : this.getSpawnLocation().getWorld().getPlayers()) {
            CorePlugin.getInstance().getNpcHandler().getSendTask().addPackets(
                    player.getUniqueId(),
                    this.entity.getRemovePackets()
            );
        }

        this.hologram.despawnHologram();
        this.entity.remove(Entity.RemovalReason.DISCARDED);

        this.entity = null;
        this.hologram = null;
    }

    @Override
    public void delete() {
        INPC.super.delete();

        if (this.config.getFile().exists()) this.config.getFile().delete();
    }

    @Override
    public Location getSpawnLocation() {
        if (spawnLocation == null) spawnLocation = this.coordinate.toLocation(Bukkit.getWorld(this.world));

        return spawnLocation;
    }


}