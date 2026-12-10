package dev.minechase.core.bukkit.menu.season.vault;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.season.model.SeasonVault;
import dev.minechase.core.api.util.UUIDUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class SeasonVaultAdminMenu extends IPagedMenu {

    private final List<SeasonVault> seasonVaults;

    public SeasonVaultAdminMenu(List<SeasonVault> seasonVaults) {
        this.seasonVaults = seasonVaults;
    }

    @Override
    public String getPageTitle(Player player) {
        return "Season Vault Admin";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        return this.seasonVaults.stream().map(SeasonVaultButton::new).map(b -> (IButton)b).toList();
    }

    public class SeasonVaultButton extends IButton {

        private final SeasonVault seasonVault;

        public SeasonVaultButton(SeasonVault seasonVault) {
            this.seasonVault = seasonVault;
        }

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.PLAYER_HEAD)
                    .displayName(CC.translate("&6&lSeason Vault &7" + UUIDUtils.getName(this.seasonVault.getOwnerUUID())))
                    .lore(
                            "&fSize: &e" + this.seasonVault.getBase64Items().size(),
                            "&fServer: &b" + this.seasonVault.getServerName(),
                            " ",
                            "&7Click to view contents"
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new SeasonVaultViewMenu(this.seasonVault).openMenu(player);
        }
    }
}
