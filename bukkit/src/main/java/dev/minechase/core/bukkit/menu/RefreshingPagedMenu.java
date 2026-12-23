package dev.minechase.core.bukkit.menu;

import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/**
 * A paged menu whose entries can change after it was first opened, e.g. because one gets removed.
 * <p>
 * Commons keeps the first list of buttons for as long as the menu object exists. This asks for a new one every time the
 * menu is shown or updated, and not in between, so a click always hits the button the player sees.
 */
public abstract class RefreshingPagedMenu extends IPagedMenu {

    @Override
    public Inventory createInventory(Player player) {
        this.pagedButtons.clear();
        // The page they were on may be gone now.
        this.page = Math.min(this.page, this.getMaxPages(player));

        return super.createInventory(player);
    }

}
