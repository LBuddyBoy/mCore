package dev.minechase.core.bukkit.menu.server;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.util.ItemFactory;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.function.Supplier;

@AllArgsConstructor
class BackButton extends IButton {

    private final Supplier<IMenu> menu;

    @Override
    public ItemStack getItem(Player player) {
        return new ItemFactory(Material.ARROW).displayName("&cGo Back").build();
    }

    @Override
    public void action(Player player, ClickType clickType, int slot) {
        this.menu.get().openMenu(player);
    }

}
