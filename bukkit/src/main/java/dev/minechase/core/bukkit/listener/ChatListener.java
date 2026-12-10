package dev.minechase.core.bukkit.listener;

import com.google.gson.JsonArray;
import dev.lbuddyboy.commons.api.APIConstants;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.api.event.AsyncCoreChatEvent;
import dev.minechase.core.api.sync.model.GlobalChatMessage;
import dev.minechase.core.bukkit.packet.GlobalChatMessagePacket;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.concurrent.CompletableFuture;

public class ChatListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCoreChat(AsyncCoreChatEvent event) {
        if (!(event.isPublicMessage())) return;
        
        Player player = event.getPlayer();
        String serverName = CorePlugin.getInstance().getServerName();
        GlobalChatMessage message = new GlobalChatMessage(player.getUniqueId(),
                player.getName(),
                serverName,
                event.getMessage(),
                System.currentTimeMillis()
        );


        CompletableFuture.runAsync(() -> CoreAPI.getInstance().getWebsiteSyncHandler().postChatMessage(
                player.getUniqueId(),
                player.getName(),
                serverName,
                event.getMessage()
        ), CoreAPI.POOL);

        new GlobalChatMessagePacket(message, CorePlugin.getInstance().getConfig().getString("discordChatChannelId", ""), true).send();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        String serverName = CorePlugin.getInstance().getServerName();
        GlobalChatMessage message = new GlobalChatMessage(player.getUniqueId(),
                player.getName(),
                serverName,
                "**" + player.getName() + "** has joined the server.",
                System.currentTimeMillis()
        );

        new GlobalChatMessagePacket(message, CorePlugin.getInstance().getConfig().getString("discordChatChannelId", ""), false).send();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        String serverName = CorePlugin.getInstance().getServerName();
        GlobalChatMessage message = new GlobalChatMessage(player.getUniqueId(),
                player.getName(),
                serverName,
                "**" + player.getName() + "** has left the server.",
                System.currentTimeMillis()
        );

        new GlobalChatMessagePacket(message, CorePlugin.getInstance().getConfig().getString("discordChatChannelId", ""), false).send();
    }

}
