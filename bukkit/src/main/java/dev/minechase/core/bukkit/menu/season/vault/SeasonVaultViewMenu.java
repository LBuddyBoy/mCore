package dev.minechase.core.bukkit.menu.season.vault;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.ItemUtils;
import dev.minechase.core.api.season.model.SeasonVault;
import dev.minechase.core.api.season.packet.SeasonVaultUpdatePacket;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

@AllArgsConstructor
public class SeasonVaultViewMenu extends IMenu {

    private final SeasonVault seasonVault;

    @Override
    public String getTitle(Player player) {
        String addition = player.getUniqueId().equals(seasonVault.getOwnerUUID()) ? "" : " (Viewing: " + UUIDUtils.getName(seasonVault.getOwnerUUID()) + ")";
        return seasonVault.getServerName() + " Vault" + addition;
    }

    @Override
    public boolean autoFills(Player player) {
        return true;
    }

    @Override
    public int getSize(Player player) {
        return 27;
    }

    @Override
    public Map<Integer, IButton> getButtons(Player player) {
        CoreServer server = CorePlugin.getInstance().getServerHandler().getServers().get(seasonVault.getServerName());

        return new HashMap<>(){{
            for (int i = 0; i < server.getSeasonVaultSize(); i++) {
                if (i < seasonVault.getBase64Items().size()) {
                    ItemStack item = ItemUtils.itemStackFromBase64(seasonVault.getBase64Items().get(i));

                    put(11 + i, new VaultItemButton(i, item));
                } else {
                    put(11 + i, new EmptyVaultButton(i));
                }
            }
        }};
    }

    @Override
    public void openMenu(Player player) {
        CoreServer server = CorePlugin.getInstance().getServerHandler().getServers().get(seasonVault.getServerName());

        if (server == null) {
            player.sendMessage(CC.translate("&cAn error occurred while locating that server."));
            return;
        }

        super.openMenu(player);

        if (seasonVault.getBase64Items().isEmpty()) {
            player.sendMessage(" ");
            player.sendMessage(CC.translate("&eYour season vault is currently empty. You can add items by holding them in your main hand and clicking the &7'Empty Slot' &ebutton."));
            player.sendMessage(" ");

        }
    }

    @RequiredArgsConstructor
    public class EmptyVaultButton extends IButton {

        private final int index;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.BARRIER)
                    .displayName(CC.translate("&7Empty Slot"))
                    .lore(CC.translate("&7Click to add your main held item."))
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            CoreServer server = CorePlugin.getInstance().getServerHandler().getServers().get(seasonVault.getServerName());

            if (server == null || !CorePlugin.getInstance().getServerHandler().getLocalServer().getName().equalsIgnoreCase(seasonVault.getServerName())) {
                player.sendMessage(CC.translate("&cYou must be on " + seasonVault.getServerName() + " to add items to its vault."));
                return;
            }

            ItemStack item = player.getInventory().getItemInMainHand();

            if (item.getType() == Material.AIR || item.getAmount() <= 0) {
                player.sendMessage(CC.translate("&cYou must be holding an item to add it to the vault."));
                return;
            }

            player.getInventory().setItemInMainHand(null);

            if (!seasonVault.getBase64Items().isEmpty() && seasonVault.getBase64Items().size() > this.index) {
                seasonVault.getBase64Items().set(this.index, ItemUtils.itemStackToBase64(item));
            } else {
                seasonVault.getBase64Items().add(ItemUtils.itemStackToBase64(item));
            }

            new SeasonVaultUpdatePacket(seasonVault).send();

            updateMenu(player, true);
        }
    }

    @RequiredArgsConstructor
    public class VaultItemButton extends IButton {

        private final int index;
        private final ItemStack item;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(this.item.clone())
                    .displayName(CC.translate(""))
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            CoreServer server = CorePlugin.getInstance().getServerHandler().getServers().get(seasonVault.getServerName());

            if (server == null || !CorePlugin.getInstance().getServerHandler().getLocalServer().getName().equalsIgnoreCase(seasonVault.getServerName())) {
                player.sendMessage(CC.translate("&cYou must be on " + seasonVault.getServerName() + " to remove items from the vault."));
                return;
            }

            if (seasonVault.getBase64Items().size() <= this.index) return;

            seasonVault.getBase64Items().remove(this.index);
            ItemUtils.tryFit(player, this.item, false);
            new SeasonVaultUpdatePacket(seasonVault).send();
            updateMenu(player, true);
        }
    }

}
