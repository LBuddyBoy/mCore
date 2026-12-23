package dev.minechase.core.bukkit.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CoreConstants;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class GlobalMessagePacket implements Packet {

    private final List<String> messages = new ArrayList<>();
    private String staffMessage = null;

    public GlobalMessagePacket(String message) {
        this.messages.add(message);
    }

    /**
     * @param message      for everyone without core.staff
     * @param staffMessage shown instead to players with core.staff, and in console
     */
    public GlobalMessagePacket(String message, String staffMessage) {
        this(message);
        this.staffMessage = staffMessage;
    }

    public GlobalMessagePacket(List<String> messages) {
        this.messages.addAll(messages);
    }

    @Override
    public void receive() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.send(player, player.hasPermission(CoreConstants.STAFF_PERM));
        }

        this.send(Bukkit.getConsoleSender(), true);
    }

    private void send(CommandSender receiver, boolean staff) {
        if (staff && this.staffMessage != null) {
            receiver.sendMessage(CC.translate(this.staffMessage));
            return;
        }

        this.messages.forEach(s -> receiver.sendMessage(CC.translate(s)));
    }

}
