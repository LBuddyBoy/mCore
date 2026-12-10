package dev.minechase.core.bukkit.npc.listener;

import dev.lbuddyboy.commons.packet.event.PacketReceiveEvent;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.api.event.PlayerAttackNPCEvent;
import dev.minechase.core.bukkit.npc.model.INPC;
import dev.minechase.core.bukkit.npc.model.NPCAction;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spawns npcs when their world loads and runs their click actions.
 * Showing/hiding npcs to players is done by the NPC tracker task (view distance based).
 */
public class NPCListener implements Listener {

    // player -> npc name -> time the player can click that npc again
    private final Map<UUID, Map<String, Long>> clickCooldowns = new ConcurrentHashMap<>();

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        for (INPC npc : CorePlugin.getInstance().getNpcHandler().getNpcs().values()) {
            if (!npc.getWorld().equalsIgnoreCase(event.getWorld().getName())) continue;

            npc.spawnNPC();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        for (INPC npc : CorePlugin.getInstance().getNpcHandler().getNpcs().values()) {
            npc.getShownTo().remove(player.getUniqueId());
        }

        this.clickCooldowns.remove(player.getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        // the client drops every entity when changing worlds, so the tracker has to show them again
        for (INPC npc : CorePlugin.getInstance().getNpcHandler().getNpcs().values()) {
            npc.getShownTo().remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onPacketReceive(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof ServerboundInteractPacket packet)) return;
        if (packet.isUsingSecondaryAction()) return;

        Player player = event.getPlayer();
        INPC npc = CorePlugin.getInstance().getNpcHandler().getNpcById().get(packet.getEntityId());

        if (npc == null) return;

        boolean leftClick = packet.isAttack();

        // the client sends an interact packet per hand (plus an interact_at), so a short cooldown is always needed
        if (!this.tryCooldown(player, npc)) return;

        if (leftClick) {
            // PlayerAttackNPCEvent is an async event, so it's called from the packet thread like before
            Bukkit.getPluginManager().callEvent(new PlayerAttackNPCEvent(player, npc));
            npc.onEntityAttack(player);
        }

        Tasks.run(() -> {
            List<NPCAction> actions = npc.getActions().stream().filter(action -> action.matches(leftClick)).toList();

            if (actions.isEmpty()) return;

            String permission = npc.getClickPermission();

            if (permission != null && !permission.isEmpty() && !player.hasPermission(permission)) {
                player.sendMessage(CC.translate("<blend:&4;&c>You don't have permission to use this.</>"));
                return;
            }

            actions.forEach(action -> action.execute(player));
        });
    }

    private boolean tryCooldown(Player player, INPC npc) {
        Map<String, Long> cooldowns = this.clickCooldowns.computeIfAbsent(player.getUniqueId(), uuid -> new ConcurrentHashMap<>());
        long now = System.currentTimeMillis();

        if (cooldowns.getOrDefault(npc.getName(), 0L) > now) return false;

        cooldowns.put(npc.getName(), now + Math.max(250L, npc.getClickCooldown()));
        return true;
    }

}
