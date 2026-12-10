package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.bukkit.npc.model.NPCAction;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Lists an npc's click actions; they run top to bottom when a player clicks the npc.
 */
@AllArgsConstructor
public class NPCActionsMenu extends IPagedMenu {

    private final CustomNPC npc;

    @Override
    public String getPageTitle(Player player) {
        return npc.getName() + " Actions";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();
        List<NPCAction> actions = npc.getActions();

        for (int i = 0; i < actions.size(); i++) {
            buttons.add(new ActionButton(actions.get(i), i, actions.size()));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(1, new BackButton(new NPCEditorMenu(npc)));
        buttons.put(5, new AddButton());

        return buttons;
    }

    @AllArgsConstructor
    public class ActionButton extends IButton {

        private final NPCAction action;
        private final int index;
        private final int total;

        @Override
        public ItemStack getItem(Player player) {
            List<String> lore = new ArrayList<>();

            lore.add("&eTrigger&7: &f" + action.getTrigger().getDisplayName());
            lore.add("&eType&7: &f" + action.getType().getDisplayName());
            lore.add("&eValue&7: &f" + action.getValue());
            lore.add(" ");
            lore.add(CC.blend("(( Left click to edit the value ))", "&2", "&a", "&o"));
            lore.add(CC.blend("(( Right click to change the trigger ))", "&6", "&e", "&o"));
            if (index > 0) lore.add(CC.blend("(( Shift left click to run it earlier ))", "&3", "&b", "&o"));
            lore.add(CC.blend("(( Shift right click to remove ))", "&4", "&c", "&o"));

            return new ItemFactory(action.getType().getIcon())
                    .amount(Math.min(64, index + 1))
                    .displayName("&a&l#" + (index + 1) + " " + action.getType().getDisplayName())
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            List<NPCAction> actions = npc.getActions();

            if (clickType == ClickType.SHIFT_RIGHT) {
                actions.remove(action);
                npc.save();
                updateMenu(player, true);
                return;
            }

            if (clickType == ClickType.SHIFT_LEFT) {
                int current = actions.indexOf(action);

                if (current > 0) {
                    Collections.swap(actions, current, current - 1);
                    npc.save();
                }

                updateMenu(player, true);
                return;
            }

            if (clickType.isRightClick()) {
                action.setTrigger(action.getTrigger().next());
                npc.save();
                updateMenu(player, true);
                return;
            }

            NPCPrompt.ask(player, action.getType().getPrompt(), new NPCActionsMenu(npc), response -> {
                action.setValue(response.trim());
                npc.save();
            });
        }
    }

    public class AddButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.EMERALD)
                    .displayName(CC.blend("Add Action", "&2", "&a", "&l"))
                    .lore(
                            "&7Adds a command, message, queue",
                            "&7join or server send.",
                            " ",
                            CC.blend("(( Click to add ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new ActionTypeMenu().openMenu(player);
        }
    }

    public class ActionTypeMenu extends IMenu {

        @Override
        public String getTitle(Player player) {
            return "Choose an action type";
        }

        @Override
        public int getSize(Player player) {
            return 9;
        }

        @Override
        public boolean autoFills(Player player) {
            return true;
        }

        @Override
        public Map<Integer, IButton> getButtons(Player player) {
            Map<Integer, IButton> buttons = new HashMap<>();

            buttons.put(1, new BackButton(new NPCActionsMenu(npc)));

            int slot = 3;
            for (NPCAction.ActionType type : NPCAction.ActionType.values()) {
                buttons.put(slot++, new TypeButton(type));
            }

            return buttons;
        }
    }

    @AllArgsConstructor
    public class TypeButton extends IButton {

        private final NPCAction.ActionType type;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(type.getIcon())
                    .displayName(CC.blend(type.getDisplayName(), "&2", "&a", "&l"))
                    .lore(CC.blend("(( Click to add ))", "&2", "&a", "&o"))
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, type.getPrompt(), new NPCActionsMenu(npc), response -> {
                npc.getActions().add(new NPCAction(NPCAction.ClickTrigger.RIGHT, type, response.trim()));
                npc.save();
                player.sendMessage(CC.translate("<blend:&2;&a>Added a right click action. Right click it in the menu to change the trigger.</>"));
            });
        }
    }

}
