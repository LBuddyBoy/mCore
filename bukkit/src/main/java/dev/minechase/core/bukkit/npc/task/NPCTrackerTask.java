package dev.minechase.core.bukkit.npc.task;

import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.NPCHandler;
import dev.minechase.core.bukkit.npc.model.INPC;
import dev.minechase.core.bukkit.npc.model.NPCEntity;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.model.impl.MemoryNPC;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs every 2 ticks on the main thread:
 * <ul>
 *     <li>every 10 ticks, shows/hides each npc (and its hologram) as players enter/leave its view distance</li>
 *     <li>turns the heads of npcs with "look close" on towards nearby players (per player, via packets)</li>
 * </ul>
 */
public class NPCTrackerTask extends BukkitRunnable {

    public static final double LOOK_DISTANCE = 6.0D;
    private static final double EYE_HEIGHT = 1.62D;

    // npc name -> players the npc is currently turned towards
    private final Map<String, Set<UUID>> looking = new ConcurrentHashMap<>();
    private int ticks = 0;

    @Override
    public void run() {
        boolean visibilityPass = this.ticks++ % 5 == 0;
        NPCHandler handler = CorePlugin.getInstance().getNpcHandler();

        for (INPC npc : handler.getNpcs().values()) {
            if (!npc.isSpawned()) continue;

            World world = Bukkit.getWorld(npc.getWorld());
            if (world == null) continue;

            if (visibilityPass) this.updateVisibility(handler, npc, world);
            this.updateLooking(npc);
        }

        this.looking.keySet().removeIf(name -> !handler.getNpcs().containsKey(name));
    }

    private void updateVisibility(NPCHandler handler, INPC npc, World world) {
        Location location = npc.getSpawnLocation();
        double viewDistance = npc.getViewDistance();
        double maxDistanceSquared = viewDistance * viewDistance;

        // forget players that left or changed worlds (their client already dropped the entities)
        npc.getShownTo().removeIf(uuid -> {
            Player player = Bukkit.getPlayer(uuid);
            return player == null || !player.getWorld().equals(world);
        });

        for (Player player : world.getPlayers()) {
            if (handler.getNpcById().containsKey(player.getEntityId())) continue;

            boolean inRange = viewDistance <= 0 || player.getLocation().distanceSquared(location) <= maxDistanceSquared;
            boolean shown = npc.getShownTo().contains(player.getUniqueId());

            if (inRange && !shown) {
                npc.showNPC(player);
                npc.getHologram().spawnHologram(player);
            } else if (!inRange && shown) {
                npc.hideNPC(player);
                npc.getHologram().despawnHologram(player);

                Set<UUID> lookingAt = this.looking.get(npc.getName());
                if (lookingAt != null) lookingAt.remove(player.getUniqueId());
            }
        }
    }

    private void updateLooking(INPC npc) {
        Set<UUID> lookingAt = this.looking.computeIfAbsent(npc.getName(), name -> ConcurrentHashMap.newKeySet());
        NPCEntity entity = getEntity(npc);

        if (entity == null) return;

        Location location = npc.getSpawnLocation();
        double eyeHeight = EYE_HEIGHT * npc.getLooks().getScale();

        for (Player player : npc.getViewers()) {
            boolean close = npc.isLookClose() && player.getLocation().distanceSquared(location) <= LOOK_DISTANCE * LOOK_DISTANCE;

            if (close) {
                Vector direction = player.getEyeLocation().toVector().subtract(location.toVector().add(new Vector(0, eyeHeight, 0)));
                Location facing = location.clone();

                facing.setDirection(direction);
                send(player, entity.getLookPackets(facing.getYaw(), facing.getPitch()));
                lookingAt.add(player.getUniqueId());
            } else if (lookingAt.remove(player.getUniqueId())) {
                // walked away (or look close turned off): face the default direction again
                send(player, entity.getLookPackets(location.getYaw(), location.getPitch()));
            }
        }
    }

    private static NPCEntity getEntity(INPC npc) {
        if (npc instanceof CustomNPC customNPC) return customNPC.getEntity();
        if (npc instanceof MemoryNPC memoryNPC) return memoryNPC.getEntity();

        return null;
    }

    private static void send(Player player, java.util.Queue<net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>> packets) {
        CorePlugin.getInstance().getNpcHandler().getSendTask().addPackets(player.getUniqueId(), packets);
    }

}
