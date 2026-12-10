package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

@CommandAlias("armortrim|trim|atrim")
@CommandPermission("core.command.armortrim")
public class ArmorTrimCommand extends BaseCommand {

    @Subcommand("clear")
    public void clear(Player sender) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Trim Error] You need to have an item in your main hand."));
            return;
        }

        ItemMeta meta = item.getItemMeta();
        
        if (!(meta instanceof ArmorMeta armorMeta)) {
            sender.sendMessage(CC.translate("&c[Trim Error] You need to have a trimable item."));
            return;
        }
        
        armorMeta.setTrim(null);
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aTrim updated!"));
    }

    @Subcommand("set")
    @CommandCompletion("@trimMaterials @trimPatterns")
    public void set(Player sender, @Name("material") TrimMaterial material, @Name("pattern") TrimPattern pattern) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Trim Error] You need to have an item in your main hand."));
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (!(meta instanceof ArmorMeta armorMeta)) {
            sender.sendMessage(CC.translate("&c[Trim Error] You need to have a trimable item."));
            return;
        }

        armorMeta.setTrim(new ArmorTrim(material, pattern));
        item.setItemMeta(armorMeta);
        sender.sendMessage(CC.translate("&aArmor Trim updated!"));
    }

}
