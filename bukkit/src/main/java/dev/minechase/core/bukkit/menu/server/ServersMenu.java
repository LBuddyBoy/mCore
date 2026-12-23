package dev.minechase.core.bukkit.menu.server;

import dev.lbuddyboy.commons.api.util.StringUtils;
import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.model.ServerType;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.util.HeadUtil;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServersMenu extends IPagedMenu {

    @Override
    public String getPageTitle(Player player) {
        return "Core Servers";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (CoreServer server : CorePlugin.getInstance().getServerHandler().getServers().values()) {
            buttons.add(new ServerButton(server));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        if (player.hasPermission("core.command.filter")) buttons.put(5, new FilterButton());

        return buttons;
    }

    /**
     * Only Minecraft servers have chat, a queue and editable groups.
     */
    static boolean isManageable(CoreServer server) {
        return server.getServerType() == ServerType.BUKKIT;
    }

    static ItemStack createServerItem(CoreServer server, String... footer) {
        List<String> lore = new ArrayList<>(List.of(
                "&7&m------------------------",
                getUptimeLine(server),
                "&fPlatform&7: &e" + server.getServerType().getDisplayName(),
                "&fHub&7: &e" + (server.isHub() ? "&aYes" : "&cNo"),
                "&fHost&7: &e" + server.getHost(),
                "&fPort&7: &e" + server.getPort(),
                "&fStatus&7: &e" + server.getStatus().name(),
                "&fSeason Vault&7: &e" + (server.isUsingSeasonVault() ? "&aEnabled &7[" + server.getSeasonVaultSize() + "]" : "&cDisabled"),
                "&fGroups&7: &e" + StringUtils.join(server.getGroups(), ", ")
        ));

        if (isManageable(server)) {
            lore.add("&fChat&7: " + (server.isChatMuted() ? "&cMuted" : server.isChatSlowed() ? "&eSlowed &7[" + server.getSlowChatDelay() + "s]" : "&aNormal"));
        }

        lore.addAll(List.of(
                "&fQueued&7: &e" + server.getQueuePlayers().size() + (server.isQueuePaused() ? " &7[Paused]" : ""),
                "&fPlayers&7: &e" + server.getPlayerCount() + "/" + server.getMaxPlayers(),
                "&7&m------------------------"
        ));
        lore.addAll(List.of(footer));

        return new ItemFactory(
                server.isOffline() ? HeadUtil.DARK_RED_BASE_64 : server.isWhitelisted() ? HeadUtil.YELLOW_BASE_64 : HeadUtil.BLUE_BASE_64
        )
                .displayName("<blend:&6;&e>&l" + server.getName() + "</>")
                .lore(lore)
                .build();
    }

    private static String getUptimeLine(CoreServer server) {
        if (server.isOffline()) {
            return "&fDowntime&7: &c" + TimeUtils.formatIntoDetailedString(System.currentTimeMillis() - server.getStoppedAt());
        }

        if (!server.isOnline()) return "&fUptime&7: &cUnknown";

        return "&fUptime&7: &a" + TimeUtils.formatIntoDetailedString(System.currentTimeMillis() - server.getStartedAt());
    }

    @AllArgsConstructor
    public static class ServerButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            return isManageable(this.server) ? createServerItem(this.server, "&aClick to manage this server.") : createServerItem(this.server);
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (!isManageable(this.server)) return;

            new ServerManageMenu(this.server.getName()).openMenu(player);
        }

    }

    public static class FilterButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.WRITABLE_BOOK)
                    .displayName("<blend:&6;&e>&lChat Filter</>")
                    .lore(
                            "&7&m------------------------",
                            "&fWords&7: &e" + CorePlugin.getInstance().getChatHandler().getFilterList().size(),
                            "&7One list, shared by every server.",
                            "&7&m------------------------",
                            "&aClick to edit the filter."
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new FilterMenu().openMenu(player);
        }

    }

}
