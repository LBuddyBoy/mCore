package dev.minechase.core.bukkit.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.log.model.CoreLog;
import dev.minechase.core.api.log.model.CoreLogType;
import dev.minechase.core.api.log.model.LogQuery;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Shows the newest logs first and loads older ones in batches.
 */
public class ViewLogsMenu extends IPagedMenu {

    private LogQuery query;
    private final List<CoreLog> logs;
    private boolean moreLogs, loading;

    /**
     * @param query the query the logs were loaded with
     */
    public ViewLogsMenu(LogQuery query, List<CoreLog> logs) {
        this.query = query;
        this.logs = new ArrayList<>(logs);
        this.moreLogs = logs.size() >= query.limit();
    }

    @Override
    public String getPageTitle(Player player) {
        return "Viewing " + this.logs.size() + (this.moreLogs ? "+" : "") + " logs &7(" + (this.query.type() == null ? "All" : this.query.type().name()) + ")";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (CoreLog log : this.logs) {
            buttons.add(new LogButton(log));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        return new HashMap<>(){{
            put(5, new FilterButton());
            if (moreLogs) put(6, new LoadMoreButton());
        }};
    }

    /**
     * Loads logs in the background, then shows them if the player still has this menu open.
     *
     * @param next    what to load
     * @param replace true to replace the logs shown, false to add to them
     */
    private void load(Player player, LogQuery next, boolean replace) {
        if (this.loading) return;

        this.loading = true;
        Inventory inventory = player.getOpenInventory().getTopInventory();

        CorePlugin.getInstance().getLogHandler().findLogs(next).whenComplete((found, throwable) -> Tasks.run(() -> {
            this.loading = false;

            if (throwable != null) {
                BackendCommandUtil.reportFailure(player, "load", "the logs", "Log Error", throwable);
                return;
            }

            if (replace) {
                this.query = next;
                this.logs.clear();
                this.page = 1;
            }

            this.logs.addAll(found);
            this.moreLogs = found.size() >= next.limit();
            this.pagedButtons.clear();

            if (player.isOnline() && player.getOpenInventory().getTopInventory().equals(inventory)) this.updateMenu(player, true);
        }));
    }

    public boolean isActive(String s) {
        if (s.equalsIgnoreCase("All") && this.query.type() == null) return true;

        return this.query.type() != null && s.equalsIgnoreCase(this.query.type().name());
    }

    public class FilterButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            List<String> lore = new ArrayList<>();
            boolean all = isActive("All");

            lore.add("&7&m-------------------");
            lore.add((all ? "&a" : "&c") + "- All");

            for (CoreLogType type : CoreLogType.values()) {
                boolean active = isActive(type.name());

                lore.add((active ? "&a" : "&c") + "- " + type.name());
            }

            lore.add("&7&m-------------------");
            lore.add("&aClick to scroll through the filters.");
            lore.add("&7&m-------------------");

            return new ItemFactory(Material.OAK_SIGN)
                    .displayName("<blend:&6;&e>Filter by Type</>")
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            CoreLogType[] types = CoreLogType.values();
            int next = query.type() == null ? 0 : query.type().ordinal() + 1;

            // After the last type comes "All" again. A new filter starts from the newest log.
            load(player, query.withType(next < types.length ? types[next] : null).withBefore(null).withBeforeId(null), true);
        }
    }

    public class LoadMoreButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.HOPPER)
                    .displayName("<blend:&6;&e>Load Older Logs</>")
                    .lore(List.of("&7Adds the next " + query.limit() + " logs to the last page."))
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (logs.isEmpty()) return;

            load(player, query.after(logs.get(logs.size() - 1)), false);
        }
    }

    @AllArgsConstructor
    public class LogButton extends IButton {

        private final CoreLog log;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.getMaterial(log.getDisplayMaterial()))
                    .displayName(log.getTitle())
                    .lore(log.getLog())
                    .build();
        }

    }

}
