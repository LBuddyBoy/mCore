package dev.minechase.core.bukkit.npc.model;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.datafixers.util.Pair;
import dev.lbuddyboy.commons.CommonsPlugin;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.model.packet.NPCChannel;
import dev.minechase.core.bukkit.npc.model.packet.NPCConnection;
import dev.minechase.core.bukkit.npc.model.packet.NPCPacketGameListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class NPCEntity extends ServerPlayer {

    private final INPC npc;

    public NPCEntity(INPC npc) {
        super(((CraftWorld) npc.getSpawnLocation().getWorld()).getHandle().getServer(), ((CraftWorld) npc.getSpawnLocation().getWorld()).getHandle(), new GameProfile(npc.getUniqueId(), "NPC_" + npc.getUniqueId().toString().substring(0, 5)), ClientInformation.createDefault());
        this.npc = npc;

        gameProfile.getProperties().put("textures", new Property(
                "textures",
                npc.getSkinTexture(),
                npc.getSkinSignature()
        ));

        this.npc.onEntityCreate(this);

        this.setUUID(npc.getUniqueId());
        this.setRot(npc.getSpawnLocation().getYaw(), npc.getSpawnLocation().getPitch());
        this.setPos(npc.getSpawnLocation().getX(), npc.getSpawnLocation().getY(), npc.getSpawnLocation().getZ());
        this.setCustomNameVisible(false);
        this.setCustomName(null);
        this.connection = new NPCPacketGameListener(
                this.getServer(),
                new NPCConnection(PacketFlow.CLIENTBOUND),
                this,
                CommonListenerCookie.createInitial(this.getGameProfile(), false)
        );

        this.connection.connection.channel = new NPCChannel();
    }

    public Queue<Packet<ClientGamePacketListener>> getCreatePackets(Player viewer) {
        this.setCustomNameVisible(false);
        this.setCustomName(null);
        this.updateGameProfile(viewer);

        Queue<Packet<ClientGamePacketListener>> packets = new ConcurrentLinkedQueue<>();

        packets.add(new ClientboundPlayerInfoUpdatePacket(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER, this));
        packets.add(new ClientboundAddEntityPacket(
                this.getId(),
                this.getUUID(),
                npc.getSpawnLocation().getX(),
                npc.getSpawnLocation().getY(),
                npc.getSpawnLocation().getZ(),
                npc.getSpawnLocation().getPitch(),
                npc.getSpawnLocation().getYaw(),
                EntityType.PLAYER,
                0,
                Vec3.ZERO,
                0.0D
        ));
        packets.add(new ClientboundTeleportEntityPacket(
                this.getId(),
                new PositionMoveRotation(this.position(), this.getDeltaMovement(), this.getYRot(), this.getXRot()),
                Collections.emptySet(),
                this.onGround
        ));
        packets.add(new ClientboundSetEquipmentPacket(this.getId(), List.of(
                new Pair<>(EquipmentSlot.HEAD, ItemStack.fromBukkitCopy(this.npc.getHelmet())),
                new Pair<>(EquipmentSlot.CHEST, ItemStack.fromBukkitCopy(this.npc.getChestplate())),
                new Pair<>(EquipmentSlot.LEGS, ItemStack.fromBukkitCopy(this.npc.getLeggings())),
                new Pair<>(EquipmentSlot.FEET, ItemStack.fromBukkitCopy(this.npc.getBoots())),
                new Pair<>(EquipmentSlot.MAINHAND, ItemStack.fromBukkitCopy(this.npc.getMainHandItem())),
                new Pair<>(EquipmentSlot.OFFHAND, ItemStack.fromBukkitCopy(this.npc.getOffHandItem()))
        )));
        packets.add(new ClientboundRotateHeadPacket(this, Mth.packDegrees(this.getYHeadRot())));
        packets.add(new ClientboundSetEntityDataPacket(this.getId(), this.getEntityData().getNonDefaultValues()));

        return packets;
    }

    public Queue<Packet<ClientGamePacketListener>> getUpdatePackets(Player viewer) {
        this.setCustomNameVisible(false);
        this.setCustomName(null);
        this.setPos(npc.getSpawnLocation().getX(), npc.getSpawnLocation().getY(), npc.getSpawnLocation().getZ());
        this.setRot(npc.getSpawnLocation().getYaw(), npc.getSpawnLocation().getPitch());
        this.setYHeadRot(this.getYRot());
        this.setYBodyRot(this.getXRot());
        this.updateGameProfile(viewer);

        Queue<Packet<ClientGamePacketListener>> packets = new ConcurrentLinkedQueue<>();

        packets.add(new ClientboundTeleportEntityPacket(
                this.getId(),
                new PositionMoveRotation(this.position(), this.getDeltaMovement(), this.getYRot(), this.getXRot()),
                Collections.emptySet(),
                this.onGround
        ));
        packets.add(new ClientboundSetEquipmentPacket(this.getId(), List.of(
                new Pair<>(EquipmentSlot.HEAD, ItemStack.fromBukkitCopy(this.npc.getHelmet())),
                new Pair<>(EquipmentSlot.CHEST, ItemStack.fromBukkitCopy(this.npc.getChestplate())),
                new Pair<>(EquipmentSlot.LEGS, ItemStack.fromBukkitCopy(this.npc.getLeggings())),
                new Pair<>(EquipmentSlot.FEET, ItemStack.fromBukkitCopy(this.npc.getBoots())),
                new Pair<>(EquipmentSlot.MAINHAND, ItemStack.fromBukkitCopy(this.npc.getMainHandItem())),
                new Pair<>(EquipmentSlot.OFFHAND, ItemStack.fromBukkitCopy(this.npc.getOffHandItem()))
        )));
        packets.add(new ClientboundRotateHeadPacket(this, Mth.packDegrees(this.getYHeadRot())));
        packets.add(new ClientboundSetEntityDataPacket(this.getId(), this.getEntityData().getNonDefaultValues()));

        return packets;
    }

    public Queue<Packet<ClientGamePacketListener>> getRemovePackets() {
        Queue<Packet<ClientGamePacketListener>> packets = new ConcurrentLinkedQueue<>();

        packets.add(new ClientboundPlayerInfoRemovePacket(List.of(this.getUUID())));
        packets.add(new ClientboundRemoveEntitiesPacket(this.getId()));

        return packets;
    }

    public void updateGameProfile(Player viewer) {
        Objects.requireNonNull(gameProfile.getId(), "NPC profile UUID is null");
        Objects.requireNonNull(gameProfile.getName(), "NPC profile name is null");
        if (gameProfile.getName().length() > 16) throw new IllegalArgumentException("NPC name > 16 chars");

        Collection<Property> props = gameProfile.getProperties().get("textures");
        if (props.isEmpty()) throw new IllegalStateException("Missing textures property");
        for (Property p : props) {
            if (!"textures".equals(p.name())) throw new IllegalStateException("Property name must be 'textures'");
            if (p.value() == null || p.value().isEmpty())
                throw new IllegalStateException("textures value missing");
        }

        gameProfile.getProperties().put("textures", new Property(
                "textures",
                npc.getSkinTexture(),
                npc.getSkinSignature()
        ));
    }

}