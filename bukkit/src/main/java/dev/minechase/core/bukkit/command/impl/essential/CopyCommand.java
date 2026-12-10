package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.bukkit.contexts.OnlinePlayer;
import dev.lbuddyboy.commons.util.CC;
import org.bukkit.entity.Player;

/**
 * @author LBuddyBoy (dev.lbuddyboy)
 * @project LBuddyBoy Development
 * @file dev.lbuddyboy.arrow.command.staff
 * @since 1/15/2024
 */
public class CopyCommand extends BaseCommand {

    @CommandAlias("cpinv|cpfrom")
    @CommandPermission("core.command.copyinv")
    public void cpInv(Player sender, @Name("target") OnlinePlayer online) {
        Player player = online.getPlayer();

        sender.getInventory().setContents(player.getInventory().getContents());
        sender.getInventory().setArmorContents(player.getInventory().getArmorContents());
        sender.setHealth(player.getHealth());
        sender.setFoodLevel(player.getFoodLevel());
        player.getActivePotionEffects().forEach(sender::addPotionEffect);

        sender.sendMessage(CC.blend("[Inventory Copy] " + player.getName() + "'s inventory has just been copied to you.", "&a", "&7"));
    }

    @CommandAlias("cpto|copyto")
    @CommandPermission("core.command.copy")
    public void cpTo(Player sender, @Name("target") OnlinePlayer online) {
        Player player = online.getPlayer();

        player.getInventory().setContents(sender.getInventory().getContents());
        player.getInventory().setArmorContents(sender.getInventory().getArmorContents());
        player.setHealth(sender.getHealth());
        player.setFoodLevel(sender.getFoodLevel());
        sender.getActivePotionEffects().forEach(player::addPotionEffect);


        sender.sendMessage(CC.translate("&6Your inventory has been applied to &f" + player.getDisplayName() + "&6."));
        sender.sendMessage(CC.blend("[Inventory Copy] Your inventory has just been copied to " + player.getName() + "!", "&a", "&7"));
    }

}
