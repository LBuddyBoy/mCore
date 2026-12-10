package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

public class AnvilCommand extends BaseCommand {

    @CommandAlias("anvil")
    @CommandPermission("core.command.anvil")
    public void anvil(Player sender) {
        if (CorePlugin.getInstance().getServerHandler().getLocalServer().isHub()) {
            sender.sendMessage(CC.blend("[Anvil Error] You cannot use this in the hub servers.", "&4", "&c"));
            return;
        }

        sender.openInventory(Bukkit.createInventory(null, InventoryType.ANVIL));
    }

}
