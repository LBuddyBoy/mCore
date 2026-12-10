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
import net.minecraft.ChatFormatting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.scores.Team;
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
        this.applyLooks();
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
        this.applyLooks();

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
        packets.add(this.getAttributesPacket());
        packets.addAll(this.getTeamPackets());

        return packets;
    }

    public Queue<Packet<ClientGamePacketListener>> getUpdatePackets(Player viewer) {
        this.setCustomNameVisible(false);
        this.setCustomName(null);
        this.setPos(npc.getSpawnLocation().getX(), npc.getSpawnLocation().getY(), npc.getSpawnLocation().getZ());
        this.setRot(npc.getSpawnLocation().getYaw(), npc.getSpawnLocation().getPitch());
        this.setYHeadRot(this.getYRot());
        this.setYBodyRot(this.getYRot());
        this.updateGameProfile(viewer);
        this.applyLooks();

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
        // packAll (not getNonDefaultValues) so switching a look back to its default (no glow, standing) reaches the client
        packets.add(new ClientboundSetEntityDataPacket(this.getId(), this.getEntityData().packAll()));
        packets.add(this.getAttributesPacket());
        packets.add(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(this.createTeam(), false));

        return packets;
    }

    public Queue<Packet<ClientGamePacketListener>> getRemovePackets() {
        Queue<Packet<ClientGamePacketListener>> packets = new ConcurrentLinkedQueue<>();

        packets.add(new ClientboundPlayerInfoRemovePacket(List.of(this.getUUID())));
        packets.add(new ClientboundRemoveEntitiesPacket(this.getId()));
        packets.add(ClientboundSetPlayerTeamPacket.createRemovePacket(this.createTeam()));

        return packets;
    }

    /**
     * Copies the NPC's {@link NPCLooks} (pose, glow, scale, skin layers) onto this entity.
     */
    public void applyLooks() {
        NPCLooks looks = this.npc.getLooks();
        Pose pose = looks.getPose().getPose();

        this.setPose(pose);
        this.setShiftKeyDown(pose == Pose.CROUCHING);
        this.setSwimming(pose == Pose.SWIMMING);
        this.setGlowingTag(looks.isGlowing());
        this.getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, looks.isSkinLayers() ? (byte) 0x7F : (byte) 0);

        AttributeInstance scale = this.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(looks.getScale());
    }

    public Packet<ClientGamePacketListener> getAttributesPacket() {
        AttributeInstance scale = this.getAttribute(Attributes.SCALE);

        return new ClientboundUpdateAttributesPacket(this.getId(), scale == null ? List.of() : List.of(scale));
    }

    /**
     * Each NPC gets its own client-side team: it hides the NPC's real (random) name tag and sets the glow color.
     */
    public PlayerTeam createTeam() {
        PlayerTeam team = new PlayerTeam(new Scoreboard(), "npc_" + this.npc.getUniqueId().toString().substring(0, 12));

        team.setNameTagVisibility(Team.Visibility.NEVER);
        team.setCollisionRule(Team.CollisionRule.NEVER);
        team.setColor(this.npc.getLooks().isGlowing() ? this.npc.getLooks().getGlowColor().getFormatting() : ChatFormatting.RESET);

        return team;
    }

    public List<Packet<ClientGamePacketListener>> getTeamPackets() {
        PlayerTeam team = this.createTeam();

        return List.of(
                ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, true),
                ClientboundSetPlayerTeamPacket.createPlayerPacket(team, this.getGameProfile().getName(), ClientboundSetPlayerTeamPacket.Action.ADD)
        );
    }

    /**
     * Turns the NPC's head (and body) for one viewer only.
     */
    public Queue<Packet<ClientGamePacketListener>> getLookPackets(float yaw, float pitch) {
        Queue<Packet<ClientGamePacketListener>> packets = new ConcurrentLinkedQueue<>();

        packets.add(new ClientboundRotateHeadPacket(this, Mth.packDegrees(yaw)));
        packets.add(new ClientboundMoveEntityPacket.Rot(this.getId(), Mth.packDegrees(yaw), Mth.packDegrees(pitch), true));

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

        // the property map is a multimap: put() alone ADDS a second textures entry and the client keeps
        // using the first (original) one, which is why skin changes never showed up. Replace it instead.
        gameProfile.getProperties().removeAll("textures");
        gameProfile.getProperties().put("textures", new Property(
                "textures",
                npc.getSkinTexture(),
                npc.getSkinSignature()
        ));
    }

}