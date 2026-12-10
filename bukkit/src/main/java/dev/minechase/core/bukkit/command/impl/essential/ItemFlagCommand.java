package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

@CommandAlias("itemflag|if")
@CommandPermission("core.command.itemflag")
public class ItemFlagCommand extends BaseCommand {

    @Subcommand("clear")
    public void clear(Player sender) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Item Flag Error] You need to have an item in your main hand."));
            return;
        }

        ItemMeta meta = item.getItemMeta();

        meta.removeItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aItem flags updated!"));
    }

    @Subcommand("remove")
    @CommandCompletion("@itemFlags")
    public void remove(Player sender, @Name("flag") ItemFlag flag) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Item Flag Error] You need to have an item in your main hand."));
            return;
        }

        ItemMeta meta = item.getItemMeta();

        meta.removeItemFlags(flag);
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aItem flags updated!"));
    }

    @Subcommand("add")
    @CommandCompletion("@itemFlags")
    public void add(Player sender, @Name("flag") ItemFlag flag) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Item Flag Error] You need to have an item in your main hand."));
            return;
        }

        ItemMeta meta = item.getItemMeta();

        meta.addItemFlags(flag);
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aItem Flags updated!"));
    }

}
