package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.entity.Player;

public class LinkCommand extends BaseCommand {

    @CommandAlias("discord|disc|cord")
    public void discord(Player sender) {
        sender.sendMessage(CC.translate("&9Discord: https://steelpvp.com/discord"));
    }

    @CommandAlias("store")
    public void store(Player sender) {
        sender.sendMessage(CC.translate("&aStore: https://steelpvp.com/store"));
    }

    @CommandAlias("website|site")
    public void website(Player sender) {
        sender.sendMessage(CC.translate("&eWebsite: https://steelpvp.com"));
    }

}
