package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Subcommand;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

@CommandAlias("lore")
@CommandPermission("core.command.lore")
public class LoreCommand extends BaseCommand {

    @Subcommand("set")
    public void lore(Player sender, @Name("lore") String lore) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Lore Error] You need to have an item in your main hand."));
            return;
        }

        lore = lore.replace("\\n", "\n");
        ItemMeta meta = item.getItemMeta();
        meta.setLore(CC.translate(Arrays.asList(lore.split("\n"))));
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aLore updated!"));
    }

    @Subcommand("clear")
    public void clear(Player sender) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Lore Error] You need to have an item in your main hand."));
            return;
        }

        ItemMeta meta = item.getItemMeta();
        meta.setLore(null);
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aLore updated!"));
    }

    @Subcommand("remove")
    public void remove(Player sender, @Name("line") int line) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Lore Error] You need to have an item in your main hand."));
            return;
        }

        List<String> lore = new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.getLore() != null) lore.addAll(meta.getLore());
        if (line > lore.size() || line <= 0) {
            sender.sendMessage(CC.translate("&c[Lore Error] The line provided is too high or is too low."));
            return;
        }

        lore.remove(line - 1);
        meta.setLore(CC.translate(lore));
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aLore updated!"));
    }

    @Subcommand("setline")
    public void setLine(Player sender, @Name("line") int line, @Name("lore") String text) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Lore Error] You need to have an item in your main hand."));
            return;
        }

        List<String> lore = new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.getLore() != null) lore.addAll(meta.getLore());
        if (line > lore.size() || line <= 0) {
            sender.sendMessage(CC.translate("&c[Lore Error] The line provided is too high or is too low."));
            return;
        }

        lore.set(line - 1, text);
        meta.setLore(CC.translate(lore));
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aLore updated!"));
    }

    @Subcommand("add")
    public void add(Player sender, @Name("lore") String text) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Lore Error] You need to have an item in your main hand."));
            return;
        }

        List<String> lore = new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.getLore() != null) lore.addAll(meta.getLore());

        lore.add(text);
        meta.setLore(CC.translate(lore));
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aLore updated!"));
    }

    @Subcommand("insert")
    public void insert(Player sender, @Name("after") int after, @Name("lore") String text) {
        PlayerInventory inventory = sender.getInventory();
        ItemStack item = inventory.getItemInMainHand();

        if (item.getType() == Material.AIR) {
            sender.sendMessage(CC.translate("&c[Lore Error] You need to have an item in your main hand."));
            return;
        }

        LinkedList<String> lore = new LinkedList<>();
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.getLore() != null) lore.addAll(meta.getLore());
        if (after > lore.size() || after <= 0) {
            sender.sendMessage(CC.translate("&c[Lore Error] The line provided is too high or is too low."));
            return;
        }

        lore.add(after, text);
        meta.setLore(CC.translate(lore));
        item.setItemMeta(meta);
        sender.sendMessage(CC.translate("&aLore updated!"));
    }

}
