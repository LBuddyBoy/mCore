package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import org.bukkit.command.CommandSender;

import java.util.List;

public class BroadcastCommand extends BaseCommand {

    @CommandAlias("rawbc|broadcastraw|bcraw")
    @CommandPermission("core.command.broadcast")
    public void broadcast(CommandSender sender, @Name("scopes") @Optional @Single String scopes, @Optional @Name("message") String text) {
        if (text == null) {
            text = scopes;
            scopes = "GLOBAL";
        }

        List<String> scopesList = List.of(scopes.toUpperCase().split(","));

        new AlertCommand.AlertPacket(List.of(text.split("\\{nl}")), scopesList).send();
    }

}
