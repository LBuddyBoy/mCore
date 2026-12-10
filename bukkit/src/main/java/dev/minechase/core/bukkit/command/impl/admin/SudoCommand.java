package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import co.aikar.commands.bukkit.contexts.OnlinePlayer;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SudoCommand extends BaseCommand {

    @CommandAlias("sudo")
    @CommandPermission("core.command.sudo")
    @CommandCompletion("@players")
    public void sudo(CommandSender sender, @Name("player") @Single OnlinePlayer player, @Name("message") String message) {
        player.getPlayer().chat(message);
        player.getPlayer().sendMessage(CC.translate("&aSudoed " + player.getPlayer().getName() + " to '" + message + "'!"));

    }

    @CommandAlias("sudoall")
    @CommandPermission("core.command.sudo")
    public void sudo(CommandSender sender, @Name("message") String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            sudo(sender, new OnlinePlayer(player), message);
        }
    }

}
