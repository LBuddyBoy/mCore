package dev.minechase.core.bukkit.menu;

import dev.lbuddyboy.commons.api.util.StringUtils;
import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.bukkit.util.HeadUtil;
import dev.minechase.core.bukkit.util.RankView;
import lombok.AllArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Every permission a rank gives, including the ones it inherits. View only.
 */
@AllArgsConstructor
public class ViewRankPermissionsMenu extends IPagedMenu {

    private final Rank rank;

    @Override
    public String getPageTitle(Player player) {
        return this.rank.getName() + " Permissions";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (RankView.RankPermission permission : RankView.getPermissions(this.rank)) {
            buttons.add(new PermissionButton(permission.source(), permission.permission()));
        }

        return buttons;
    }

    @AllArgsConstructor
    public class PermissionButton extends IButton {

        private final Rank source;
        private final ScopedPermission permission;

        @Override
        public ItemStack getItem(Player player) {
            String texture = HeadUtil.DARK_GREEN_BASE_64;

            if (this.permission.isTemporary()) texture = HeadUtil.YELLOW_BASE_64;
            if (this.permission.isExpired()) texture = HeadUtil.DARK_RED_BASE_64;

            return new ItemFactory(texture)
                    .displayName((this.permission.isExpired() ? "&c" : "&6") + this.permission.getPermissionNode())
                    .lore(
                            "&7&m--------------------------",
                            "&fFrom&7: &e" + (this.source == rank ? "This rank" : this.source.getName() + " &7(inherited)"),
                            "&fDuration&7: &a" + this.permission.getDurationString(),
                            "&fScopes&7: &b" + StringUtils.join(this.permission.getScopes(), ", "),
                            "&fAdded By&7: &e" + RankView.getAddedBy(this.permission),
                            "&fAdded At&7: &e" + this.permission.getSentAtDate(),
                            "&7&m--------------------------"
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {

        }

    }

}
