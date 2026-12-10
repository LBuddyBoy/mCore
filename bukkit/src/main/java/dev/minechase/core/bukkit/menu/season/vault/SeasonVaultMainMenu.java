package dev.minechase.core.bukkit.menu.season.vault;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.season.model.SeasonVault;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.bukkit.CorePlugin;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SeasonVaultMainMenu extends IMenu {

    private final UUID playerUUID;

    public SeasonVaultMainMenu(UUID playerUUID) {
        this.playerUUID = playerUUID;
    }

    @Override
    public String getTitle(Player player) {
        return "Season Vaults";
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
        Map<Integer, IButton> buttons = new HashMap<>();
        CoreServer localServer = CorePlugin.getInstance().getServerHandler().getLocalServer();

        int index = 0;
        for (CoreServer server : CorePlugin.getInstance().getServerHandler().getServers().values()) {
            if (!server.isUsingSeasonVault()) continue;

            buttons.put(11 + index, new SeasonVaultServerButton(server));
            index++;
        }

        return buttons;
    }

    @RequiredArgsConstructor
    public class SeasonVaultServerButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.BEACON)
                    .displayName("&b&l" + server.getName() + " Season Vault")
                    .lore(
                            "",
                            "&aClick to access your season vault",
                            "&afor the " + server.getName() + " server.",
                            ""
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            player.sendMessage(CC.translate("&eLoading your season vault for " + server.getName() + "..."));
            CorePlugin.getInstance().getSeasonVaultHandler().getValue(playerUUID, server.getName(), new SeasonVault(playerUUID, server.getName())).whenCompleteAsync((seasonVault, throwable) -> {
                if (throwable != null) {
                    throwable.printStackTrace();
                    return;
                }

                new SeasonVaultViewMenu(seasonVault).openMenu(player);
            });
        }
    }

}
