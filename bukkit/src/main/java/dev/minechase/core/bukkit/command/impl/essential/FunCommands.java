package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.Cooldown;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

public class FunCommands extends BaseCommand {

    private final Cooldown kittyCannonCooldown = new Cooldown(10);

    @CommandAlias("kittycannon")
    @CommandPermission("core.command.kittycannon")
    public void kittycannon(Player sender) {
        if (kittyCannonCooldown.isActive(sender.getUniqueId())) {
            sender.sendMessage(CC.translate("&cYou must wait before using the Kitty Cannon again."));
            return;
        }

        kittyCannonCooldown.apply(sender.getUniqueId());

        sender.getWorld().spawn(sender.getEyeLocation(), Cat.class, cat -> {
            cat.setOwner(sender);
            cat.setInvulnerable(true);
            cat.setSitting(false);
            cat.setLeashHolder(sender);
            cat.setVelocity(sender.getLocation().getDirection().multiply(2));

            Bukkit.getScheduler().runTaskLater(CorePlugin.getInstance(), () -> {
                if (!cat.isDead()) {
                    cat.getWorld().createExplosion(cat.getLocation(), 2F, false, false);
                    cat.remove();
                }
            }, 40L);
        });
    }

}
