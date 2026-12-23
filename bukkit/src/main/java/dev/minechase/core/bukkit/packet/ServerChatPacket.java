package dev.minechase.core.bukkit.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.api.BukkitChatHandler;

/**
 * Mutes, unmutes, slows or unslows the chat of one server from any other server.
 */
public class ServerChatPacket implements Packet {

    private final String serverName;
    private final String senderName;
    private final Action action;
    private final int slowDelay;
    private final long duration;

    private ServerChatPacket(String serverName, String senderName, Action action, int slowDelay, long duration) {
        this.serverName = serverName;
        this.senderName = senderName;
        this.action = action;
        this.slowDelay = slowDelay;
        this.duration = duration;
    }

    public static ServerChatPacket mute(String serverName, String senderName, long duration) {
        return new ServerChatPacket(serverName, senderName, Action.MUTE, 0, duration);
    }

    public static ServerChatPacket unmute(String serverName, String senderName) {
        return new ServerChatPacket(serverName, senderName, Action.UNMUTE, 0, 0L);
    }

    public static ServerChatPacket slow(String serverName, String senderName, int slowDelay, long duration) {
        return new ServerChatPacket(serverName, senderName, Action.SLOW, slowDelay, duration);
    }

    public static ServerChatPacket unslow(String serverName, String senderName) {
        return new ServerChatPacket(serverName, senderName, Action.UNSLOW, 0, 0L);
    }

    @Override
    public void receive() {
        if (!CorePlugin.getInstance().getServerName().equalsIgnoreCase(this.serverName)) return;

        Tasks.run(() -> {
            BukkitChatHandler chatHandler = CorePlugin.getInstance().getChatHandler();

            switch (this.action) {
                case MUTE -> chatHandler.mute(this.senderName, this.duration);
                case UNMUTE -> chatHandler.unmute(this.senderName);
                case SLOW -> chatHandler.slowChat(this.senderName, this.slowDelay, this.duration);
                case UNSLOW -> chatHandler.unslowChat(this.senderName);
            }
        });
    }

    private enum Action {
        MUTE, UNMUTE, SLOW, UNSLOW
    }

}
