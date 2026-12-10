package dev.minechase.core.bukkit.util.packet;

import dev.lbuddyboy.commons.CommonsPlugin;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class PacketSendTask extends BukkitRunnable {

    private final Map<UUID, Queue<Packet<ClientGamePacketListener>>> packets = new ConcurrentHashMap<>();

    public PacketSendTask() {
        this.runTaskTimerAsynchronously(CommonsPlugin.getInstance(), 0L, 0L);
    }

    @Override
    public void run() {
        for (Map.Entry<UUID, Queue<Packet<ClientGamePacketListener>>> entry : this.packets.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());

            if (player == null) {
                this.packets.remove(entry.getKey());
                continue;
            }

            ServerGamePacketListenerImpl connection = ((CraftPlayer) player).getHandle().connection;

            if (entry.getValue().size() <= 4096) {
                ClientboundBundlePacket packet = new ClientboundBundlePacket((Collection)entry.getValue());

                connection.connection.channel.write(packet);
                connection.connection.channel.flush();

                this.packets.remove(entry.getKey());
                continue;
            }

            Queue<Queue<Packet<ClientGamePacketListener>>> sortedPackets = new ConcurrentLinkedQueue<>();

            Queue<Packet<ClientGamePacketListener>> packets = new ConcurrentLinkedQueue<>();

            for (Packet<ClientGamePacketListener> packet : entry.getValue()) {
                if (packets.size() >= 4096) {
                    sortedPackets.add(packets);
                    packets = new ConcurrentLinkedQueue<>();
                }

                packets.add(packet);
            }

            for (Queue<Packet<ClientGamePacketListener>> packetList : sortedPackets) {
                ClientboundBundlePacket packet = new ClientboundBundlePacket((Collection)packetList);
                connection.connection.channel.write(packet);
            }

            connection.connection.channel.flush();
            this.packets.remove(entry.getKey());
        }
    }

    public void addPacket(UUID uuid, Packet<ClientGamePacketListener> packet) {
        this.packets.computeIfAbsent(uuid, list -> new ConcurrentLinkedQueue<>()).add(packet);
    }

    public void addPackets(UUID uuid, Queue<Packet<ClientGamePacketListener>> packet) {
        this.packets.computeIfAbsent(uuid, list -> new ConcurrentLinkedQueue<>()).addAll(packet);
    }

}