package dev.minechase.core.bukkit.api;

import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.backend.ChatBackend;
import dev.minechase.core.api.chat.ChatHandler;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BukkitChatHandler extends ChatHandler {

    public BukkitChatHandler() {
        super();
    }

    public BukkitChatHandler(ChatBackend backend) {
        super(backend);
    }

    @Override
    public void load() {
        super.load();
    }

    @Override
    public void unload() {
        super.unload();
    }

    public void slowChat(CommandSender sender, int secondsDelay, long duration) {
        this.slowChat(getSenderName(sender), secondsDelay, duration);
    }

    public void slowChat(String senderName, int secondsDelay, long duration) {
        Bukkit.broadcastMessage(CC.translate(senderName + "&a slowed the chat."));

        this.slowChat(secondsDelay, duration);
    }

    public void unslowChat(CommandSender sender) {
        this.unslowChat(getSenderName(sender));
    }

    public void unslowChat(String senderName) {
        Bukkit.broadcastMessage(CC.translate(senderName + "&a unslowed the chat."));

        this.unslowChat();
    }

    public void mute(CommandSender sender, long duration) {
        this.mute(getSenderName(sender), duration);
    }

    public void mute(String senderName, long duration) {
        Bukkit.broadcastMessage(CC.translate(senderName + "&a muted the chat."));

        this.mute(duration);
    }

    public void unmute(CommandSender sender) {
        this.unmute(getSenderName(sender));
    }

    public void unmute(String senderName) {
        Bukkit.broadcastMessage(CC.translate(senderName + "&a unmuted the chat."));

        this.unmute();
    }

    public static String getSenderName(CommandSender sender) {
        if (sender instanceof Player player) {
            User user = CorePlugin.getInstance().getUserHandler().getUser(player.getUniqueId());

            return user.getColoredName();
        }

        return "&4&lCONSOLE";
    }

}
