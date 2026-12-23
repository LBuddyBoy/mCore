package dev.minechase.core.bukkit.menu.season.vault;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.ItemUtils;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.backend.BackendRetry;
import dev.minechase.core.api.season.model.SeasonVault;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SeasonVaultViewMenu extends IMenu {

    /**
     * Vaults with an item on its way in or out, by owner and server. Clicks wait for that to finish, so an item can't be taken twice.
     */
    private static final Set<String> SAVING = ConcurrentHashMap.newKeySet();

    private SeasonVault seasonVault;

    public SeasonVaultViewMenu(SeasonVault seasonVault) {
        this.seasonVault = seasonVault;
    }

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

    /**
     * @return true if this menu may change the vault now. If it changed since the menu was opened, shows the new contents instead.
     */
    private boolean canChange(Player player) {
        if (SAVING.contains(this.savingKey())) {
            player.sendMessage(CC.translate("&cYour last change is still being saved. Try again in a moment."));
            return false;
        }

        Map<String, SeasonVault> cached = CorePlugin.getInstance().getSeasonVaultHandler().getCache().synchronous().getIfPresent(this.seasonVault.getOwnerUUID());
        SeasonVault latest = cached == null ? null : cached.get(this.seasonVault.getServerName());

        if (latest == null || latest.getBase64Items().equals(this.seasonVault.getBase64Items())) return true;

        this.seasonVault = latest;
        updateMenu(player, true);
        return false;
    }

    /**
     * Saves the vault with other items in it. Runs {@code onSaved} or {@code onFailed} on the main thread afterwards.
     */
    private void saveItems(Player player, List<String> items, Runnable onSaved, Runnable onFailed) {
        SeasonVault changed = new SeasonVault(this.seasonVault.toDocument());
        Inventory inventory = player.getOpenInventory().getTopInventory();
        String key = this.savingKey();

        changed.getBase64Items().clear();
        changed.getBase64Items().addAll(items);
        SAVING.add(key);

        CorePlugin.getInstance().getSeasonVaultHandler().pushUpdate(changed).whenComplete((ignored, throwable) -> {
            if (throwable != null) BackendCommandUtil.reportFailure(player, "save", "that season vault", "Season Vault Error", throwable);

            Tasks.run(() -> {
                SAVING.remove(key);

                if (throwable == null) {
                    this.seasonVault = changed;
                    onSaved.run();
                } else {
                    onFailed.run();
                }

                // updateMenu changes whatever is open, which may be something else by now.
                if (player.getOpenInventory().getTopInventory().equals(inventory)) updateMenu(player, true);
            });
        });
    }

    /**
     * Puts an item in the vault of a player who left before they could get it.
     */
    private void storeForOfflinePlayer(String item) {
        SeasonVault changed = new SeasonVault(this.seasonVault.toDocument());
        String key = this.savingKey();

        changed.getBase64Items().add(item);
        SAVING.add(key);

        BackendRetry.run(() -> CorePlugin.getInstance().getSeasonVaultHandler().pushUpdate(changed)).whenComplete((ignored, throwable) -> {
            SAVING.remove(key);
            if (throwable != null) {
                CorePlugin.getInstance().warning("Couldn't put an item back in the " + changed.getServerName() + " vault of " + changed.getOwnerUUID() + ": " + throwable + ". The item: " + item);
            }
        });
    }

    private String savingKey() {
        return this.seasonVault.getOwnerUUID() + ":" + this.seasonVault.getServerName();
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

            ItemStack item = player.getInventory().getItemInMainHand().clone();

            if (item.getType() == Material.AIR || item.getAmount() <= 0) {
                player.sendMessage(CC.translate("&cYou must be holding an item to add it to the vault."));
                return;
            }

            if (!canChange(player)) return;
            if (seasonVault.getBase64Items().size() >= server.getSeasonVaultSize()) return;

            String encoded = ItemUtils.itemStackToBase64(item);
            List<String> items = new ArrayList<>(seasonVault.getBase64Items());

            items.add(encoded);
            player.getInventory().setItemInMainHand(null);

            saveItems(player, items, () -> {}, () -> {
                if (player.isOnline()) {
                    ItemUtils.tryFit(player, item, false);
                } else {
                    storeForOfflinePlayer(encoded);
                }
            });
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

            if (!canChange(player)) return;

            List<String> items = new ArrayList<>(seasonVault.getBase64Items());
            String encoded = items.remove(this.index);

            // Only handed over once it is out of the vault, so a failed save can't copy it.
            saveItems(player, items, () -> {
                if (player.isOnline()) {
                    ItemUtils.tryFit(player, ItemUtils.itemStackFromBase64(encoded), false);
                } else {
                    storeForOfflinePlayer(encoded);
                }
            }, () -> {});
        }
    }

}
