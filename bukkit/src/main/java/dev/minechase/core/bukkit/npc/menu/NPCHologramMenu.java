package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.bukkit.hologram.model.HologramLine;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Edits the hologram lines above an NPC.
 */
@AllArgsConstructor
public class NPCHologramMenu extends IPagedMenu {

    private final CustomNPC npc;

    @Override
    public String getPageTitle(Player player) {
        return npc.getName() + " Hologram";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();
        List<HologramLine> lines = npc.getHologram().getLines();

        for (int i = 0; i < lines.size(); i++) {
            buttons.add(new LineButton(i, lines.get(i).getText(), lines.size()));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(1, new BackButton(new NPCEditorMenu(npc)));
        buttons.put(5, new AddLineButton());

        return buttons;
    }

    @AllArgsConstructor
    public class LineButton extends IButton {

        private final int index;
        private final String text;
        private final int total;

        @Override
        public ItemStack getItem(Player player) {
            List<String> lore = new ArrayList<>();

            lore.add("&eText&7: &f" + text);
            lore.add(" ");
            lore.add(CC.blend("(( Left click to edit ))", "&6", "&e", "&o"));
            lore.add(CC.blend("(( Right click to remove ))", "&4", "&c", "&o"));
            if (index > 0) lore.add(CC.blend("(( Shift left click to move up ))", "&3", "&b", "&o"));
            if (index < total - 1) lore.add(CC.blend("(( Shift right click to move down ))", "&3", "&b", "&o"));

            return new ItemFactory(Material.PAPER)
                    .amount(Math.min(64, index + 1))
                    .displayName("&6&lLine #" + index)
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType == ClickType.SHIFT_LEFT || clickType == ClickType.SHIFT_RIGHT) {
                int target = clickType == ClickType.SHIFT_LEFT ? index - 1 : index + 1;
                List<HologramLine> lines = npc.getHologram().getLines();

                if (target < 0 || target >= lines.size()) return;

                // swap the text of the two existing lines (IHologram#setLines respawns lines without sending create packets)
                String targetText = lines.get(target).getText();

                npc.getHologram().setLine(target, lines.get(index).getText());
                npc.getHologram().setLine(index, targetText);
                updateMenu(player, true);
                return;
            }

            if (clickType.isRightClick()) {
                npc.getHologram().removeLine(index);
                player.sendMessage(CC.translate("<blend:&4;&c>Removed line #" + index + " for the '" + npc.getName() + "' npc hologram.</>"));
                updateMenu(player, true);
                return;
            }

            NPCPrompt.ask(player, "&aType the new text for line #" + index + ".", new NPCHologramMenu(npc), response -> {
                if (!npc.getHologram().setLine(index, response)) {
                    player.sendMessage(CC.translate("<blend:&4;&c>That line no longer exists.</>"));
                    return;
                }

                player.sendMessage(CC.translate("<blend:&6;&e>Updated line #" + index + " for the '" + npc.getName() + "' npc hologram.</>"));
            });
        }
    }

    public class AddLineButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.EMERALD)
                    .displayName(CC.blend("Add Line", "&2", "&a", "&l"))
                    .lore(
                            "&7Adds a new line to the hologram.",
                            " ",
                            "&ePlaceholders &7(per viewer, live)&e:",
                            "&f%player_name% &7- viewer's name",
                            "&f%player_rank% &7- viewer's rank",
                            "&f%network_total% &7- players online",
                            "&f%server_<name>_online% &7- server count",
                            "&f%server_<name>_status% &7- server status",
                            " ",
                            CC.blend("(( Click to add ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aType the text for the new line.", new NPCHologramMenu(npc), response -> {
                npc.getHologram().addLine(response);
                player.sendMessage(CC.translate("<blend:&2;&a>Added a new line to the '" + npc.getName() + "' npc hologram.</>"));
            });
        }
    }

}
