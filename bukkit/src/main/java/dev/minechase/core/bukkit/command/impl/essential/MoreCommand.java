package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class MoreCommand extends BaseCommand {

    @CommandAlias("more|stack")
    @CommandPermission("core.command.more")
    public void stack(Player sender) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[More Error] You need to have an item in your main hand."));
            return;
        }

        inventory.setItem(EquipmentSlot.HAND, new ItemFactory(item).amount(64).build());
    }

}
