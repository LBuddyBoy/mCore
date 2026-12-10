package dev.minechase.core.bukkit.menu.season.wrapped;

import dev.lbuddyboy.commons.api.util.IModule;
import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.menu.button.FillButton;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.season.model.SeasonWrapped;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.bukkit.CorePlugin;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
public class SeasonWrappedMainMenu extends IMenu {

    private final Map<UUID, SeasonWrapped> seasonWrapped;

    @Override
    public String getTitle(Player player) {
        return "Season Wrapped";
    }

    @Override
    public int getSize(Player player) {
        return 27;
    }

    @Override
    public Map<Integer, IButton> getButtons(Player player) {
        return new HashMap<>(){{
            int slot = 11;

            List<String> serverNames = seasonWrapped.values().stream().map(SeasonWrapped::getServerName).distinct().toList();

            if (serverNames.isEmpty()) {
                put(14, new FillButton('f', new ItemFactory(Material.BARRIER).displayName("&c&lNo wrapped data found...").build()));
            } else {
                for (String serverName : serverNames) {
                    CoreServer server = CorePlugin.getInstance().getServerHandler().getServer(serverName);
                    if (server == null) continue;

                    put(slot, new SeasonServerButton(server));
                    slot++;
                }
            }
        }};
    }

    public class SeasonServerButton extends IButton {

        private final CoreServer server;

        public SeasonServerButton(CoreServer server) {
            this.server = server;
        }

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.BEACON)
                    .displayName("&6&l" + server.getName() + " Wrapped")
                    .lore("&7&o(( Click to view your " + server.getName() + " season wrapped! ))")
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new SeasonWrappedViewMenu(this.server.getName(), seasonWrapped).openMenu(player);
        }
    }

}
