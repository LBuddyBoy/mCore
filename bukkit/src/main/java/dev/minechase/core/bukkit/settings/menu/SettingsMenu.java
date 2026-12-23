package dev.minechase.core.bukkit.settings.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.settings.model.ISetting;
import dev.minechase.core.bukkit.util.WordUtil;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class SettingsMenu extends IPagedMenu {

    @Override
    public String getPageTitle(Player player) {
        return "Settings";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (ISetting setting : CorePlugin.getInstance().getSettingsHandler().getSortedSettings()) {
            if (!setting.getPermission().isEmpty() && !player.hasPermission(setting.getPermission())) continue;

            buttons.add(new SettingButton(setting));
        }

        return buttons;
    }

    /**
     * Saves everything they changed at once, so clicking a lot doesn't save a lot. Updating the menu doesn't close it.
     */
    @Override
    public void onClose(Player player) {
        super.onClose(player);

        User user = CorePlugin.getInstance().getUserHandler().getUser(player.getUniqueId());

        // Already gone, and saved, if they quit.
        if (user != null) user.save();
    }

    @AllArgsConstructor
    public class SettingButton extends IButton {

        private final ISetting setting;

        @Override
        public ItemStack getItem(Player player) {
            boolean enabled = this.setting.isEnabled(player.getUniqueId());
            String toggleText = enabled ? "(( Click to disable this setting ))" :  "(( Click to enabled this setting ))";

            return new ItemFactory(Material.getMaterial(this.setting.getDisplayMaterial()))
                    .displayName(CC.blend(this.setting.getDisplayName(), this.setting.getPrimaryColor(), this.setting.getSecondaryColor(), "&l"))
                    .lore(WordUtil.wrapText(CC.blend(this.setting.getDescription(), "&7", "&f"), 30))
                    .addToLore(
                            " ",
                            "&fStatus&7: " + (enabled ? this.setting.getEnabledText() : this.setting.getDisabledText()),
                            " ",
                            CC.blend(toggleText, this.setting.getPrimaryColor(), this.setting.getSecondaryColor(), "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            // Works right away on this server, and is saved when the menu closes.
            this.setting.toggleWithoutSaving(player.getUniqueId());
            updateMenu(player, true);
        }
    }

}
