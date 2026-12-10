package dev.minechase.core.bukkit.menu.season.wrapped;

import dev.lbuddyboy.commons.api.APIConstants;
import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.api.season.model.SeasonStatistic;
import dev.minechase.core.api.season.model.SeasonWrapped;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

@RequiredArgsConstructor
public class SeasonWrappedViewMenu extends IPagedMenu {

    private static final int[] DEFAULT_SLOTS = {
            11, 12, 13, 14, 15, 16, 17
    };


    private final String serverName;
    private final Map<UUID, SeasonWrapped> seasonWrapped;

    @Override
    public String getPageTitle(Player player) {
        return "Season Wrapped - " + serverName;
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        return new ArrayList<>(){{
            for (SeasonWrapped wrapped : seasonWrapped.values()) {
                if (!wrapped.getServerName().equalsIgnoreCase(serverName)) continue;

                add(new SeasonWrappedViewButton(wrapped));
            }
        }};
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        return new HashMap<>(){{
            put(5, new BackButton(new SeasonWrappedMainMenu(seasonWrapped)));
        }};
    }

    @Override
    public int getPreviousButtonSlot() {
        return 1;
    }

    @Override
    public int getNextPageButtonSlot() {
        return 9;
    }

    @Override
    public int getSize(Player player) {
        return 27;
    }

    @Override
    public boolean fillerItems(Player player) {
        return false;
    }

    @Override
    public int getMaxPageButtons() {
        return DEFAULT_SLOTS.length;
    }

    @Override
    public int[] getButtonSlots() {
        return DEFAULT_SLOTS;
    }

    public class SeasonWrappedViewButton extends IButton {

        private final SeasonWrapped seasonWrapped;

        public SeasonWrappedViewButton(SeasonWrapped seasonWrapped) {
            this.seasonWrapped = seasonWrapped;
        }

        @Override
        public ItemStack getItem(Player player) {
            List<String> lore = new ArrayList<>();

            for (SeasonStatistic statistic : seasonWrapped.getStatistics().values()) {
                if (statistic.getName().equalsIgnoreCase("playtime")) {
                    lore.add("&ePlaytime&7: &f" + TimeUtils.formatIntoDetailedString((int) statistic.getValue()));
                    continue;
                }
                lore.add("&e" + statistic.getName() + "&7: &f" + APIConstants.formatNumber(statistic.getValue()));
            }

            return new ItemFactory(Material.PAPER)
                    .displayName("&6&l" + seasonWrapped.getSeasonName())
                    .lore(lore)
                    .build();
        }
    }

}
