package dev.minechase.core.velocity.listener;

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.minechase.core.api.log.model.impl.NewUserLog;
import dev.minechase.core.api.server.model.QueuePlayer;
import dev.minechase.core.api.server.packet.QueuePlayerUpdatePacket;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.util.HashUtil;
import dev.minechase.core.velocity.CoreConstants;
import dev.minechase.core.velocity.CoreVelocity;
import dev.minechase.core.velocity.util.CC;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackInfoLike;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class UserListener {

    private static final long SAVE_TIMEOUT_SECONDS = 5;

    @Subscribe
    public void onLogin(LoginEvent event) {
        Player player = event.getPlayer();
        User user = CoreVelocity.getInstance().getUserHandler().loadForLogin(player.getUniqueId(), player.getUsername());

        if (user == null) {
            event.setResult(ResultedEvent.ComponentResult.denied(CC.translate("&cYour profile couldn't be loaded. Please try again in a moment.")));
            return;
        }

        boolean containsOrChanged = UUIDCache.getUuidToNames().containsKey(player.getUniqueId()) && UUIDCache.getUuidToNames().get(player.getUniqueId()).equals(player.getUsername());

        CommonsAPI.getInstance().getUUIDCache().cache(event.getPlayer().getUniqueId(), event.getPlayer().getUsername(), !containsOrChanged);

        if (user.getCurrentIpAddress() == null) {
            user.setCurrentIpAddress(HashUtil.encryptUsingKey(player.getRemoteAddress().getAddress().getHostAddress()));
        }

        if (!user.hasPlayedBefore()) {
            user.setFirstJoinAt(System.currentTimeMillis());
            new NewUserLog(player.getUniqueId()).createLog();
        }

        CoreVelocity.getInstance().getUserHandler().addUser(user);
        this.saveBeforeJoining(user);

        QueuePlayer queuePlayer = CoreVelocity.getInstance().getServerHandler().getQueuePlayer(player.getUniqueId());

        if (queuePlayer != null) {
            queuePlayer.setOfflineAt(0L);
            new QueuePlayerUpdatePacket(queuePlayer).send();
        }

        if (!player.hasPermission("core.staff")) return;

        CoreConstants.broadcastToStaff(
                CC.translate("&9[Staff] " + user.getDisplayName() + "&a connected to the network"),
                100L
        );

//        try {
//            player.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
//                    .packs(ResourcePackInfo.resourcePackInfo(
//                            UUID.randomUUID(), //
//                            new URI(""),
//                            "" // hash
//                    ))
//                    .prompt(CC.translate("Test pack"))
//                    .required(true)
//                    .build()
//            );
//        } catch (Exception e) {
//            e.printStackTrace();
//        }

    }

    /**
     * The server the player joins next loads them from the database, so what was filled in here has to be there first.
     */
    private void saveBeforeJoining(User user) {
        try {
            user.saveNow().get(SAVE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            CoreVelocity.getInstance().warning("Couldn't save " + user.getName() + " before they joined: " + e);
        }
    }

    @Subscribe(priority = Short.MAX_VALUE)
    public void onSwitch(ServerConnectedEvent event) {
        RegisteredServer previousServer = event.getPreviousServer().orElse(null);
        RegisteredServer newServer = event.getServer();
        Player player = event.getPlayer();
        User user = CoreVelocity.getInstance().getUserHandler().getUser(player.getUniqueId());

        if (previousServer == null || newServer == null || user == null) return;

        CoreVelocity.getInstance().getServerHandler().getPlayerLocationStorage().saveAsync(
                player.getUniqueId(),
                newServer.getServerInfo().getName()
        );

        if (!player.hasPermission("core.staff")) return;

        String fromServer = previousServer.getServerInfo().getName();
        String toServer = newServer.getServerInfo().getName();

        CoreConstants.broadcastToStaff(
                CC.translate("&9[Staff] " + user.getDisplayName() + "&e switched from &7" + fromServer + " &eto &a" + toServer),
                100L
        );
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        Player player = event.getPlayer();

        User user = CoreVelocity.getInstance().getUserHandler().getUser(player.getUniqueId());

        // They were turned away before their profile was loaded.
        if (user == null) return;

        user.save();

        CoreVelocity.getInstance().getUserHandler().getUsers().remove(player.getUniqueId());

        CoreVelocity.getInstance().getServerHandler().getPlayerLocationStorage().deleteAsync(player.getUniqueId());

        QueuePlayer queuePlayer = CoreVelocity.getInstance().getServerHandler().getQueuePlayer(player.getUniqueId());

        if (queuePlayer != null) {
            queuePlayer.setOfflineAt(System.currentTimeMillis() + 60_000L);
            new QueuePlayerUpdatePacket(queuePlayer).send();
        }

        if (!player.hasPermission("core.staff")) return;

        CoreConstants.broadcastToStaff(
                CC.translate("&9[Staff] " + user.getDisplayName() + "&c disconnected from the network"),
                100L
        );
    }

}
