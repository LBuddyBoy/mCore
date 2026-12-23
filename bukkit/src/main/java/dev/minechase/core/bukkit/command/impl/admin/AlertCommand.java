package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

@CommandAlias("alert|bc")
@CommandPermission("core.command.alert")
public class AlertCommand extends BaseCommand {

    @Default
    @CommandCompletion("@scopes")
    public static void alert(CommandSender sender, @Name("servers") @Single String scopes, @Name("message") String message) {
        if (sender instanceof Player player) {
            new AlertPacket("<blend:&4;&c>&lALERT</> &7» " + message, List.of(scopes.toUpperCase().split(","))).send();
            return;
        }

        new AlertPacket("<blend:&4;&c>&lALERT</> &7» " + message, List.of(scopes.toUpperCase().split(","))).send();
    }

    public static class AlertPacket implements Packet {

        private String message = null;
        private List<String> messages = null;
        private List<String> scopes = null;

        public AlertPacket(String message, List<String> scopes) {
            this.message = message;
            this.scopes = scopes;
        }

        public AlertPacket(List<String> messages, List<String> scopes) {
            this.messages = messages;
            this.scopes = scopes;
        }

        @Override
        public void receive() {
            for (String s : scopes) {
                if (s.equalsIgnoreCase("global")) {
                    execute();
                    return;
                }
                if (CorePlugin.getInstance().getServerHandler().getLocalServer().isHub() && s.equalsIgnoreCase("Hubs")) {
                    execute();
                    return;
                }
                if (CorePlugin.getInstance().getServerHandler().getLocalServer().getName().equalsIgnoreCase(s)) {
                    execute();
                    return;
                }
                if (CorePlugin.getInstance().getLocalServerGroups().stream().anyMatch(s::equalsIgnoreCase)) {
                    execute();
                    return;
                }
            }
        }

        public void execute() {
            Bukkit.getOnlinePlayers().forEach(player -> {
                if (this.message == null) {
                    this.messages.forEach(s -> player.sendMessage(CC.translate(s)));
                    return;
                }

                player.sendMessage(CC.translate(this.message));
            });

            if (this.message == null) {
                this.messages.forEach(s -> Bukkit.getConsoleSender().sendMessage(CC.translate(s)));
                return;
            }

            Bukkit.getConsoleSender().sendMessage(CC.translate(this.message));
        }

    }

}
