package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class HatCommand extends BaseCommand {

    @CommandAlias("hat")
    @CommandPermission("core.command.hat")
    public void broadcast(Player sender) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();
        ItemStack returnItem = null;

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Hat Error] You need to have an item in your main hand."));
            return;
        }

        if (inventory.getItem(EquipmentSlot.HEAD) != null) {
            returnItem = inventory.getItem(EquipmentSlot.HEAD);
        }

        inventory.setItem(EquipmentSlot.HEAD, item);
        inventory.setItemInMainHand(returnItem);
    }
}
