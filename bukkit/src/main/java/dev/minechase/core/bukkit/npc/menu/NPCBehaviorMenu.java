package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.bukkit.npc.model.INPC;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.task.NPCTrackerTask;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Head tracking, view distance, click permission and click cooldown.
 */
@AllArgsConstructor
public class NPCBehaviorMenu extends IMenu {

    private final CustomNPC npc;

    @Override
    public String getTitle(Player player) {
        return npc.getName() + " Behavior";
    }

    @Override
    public int getSize(Player player) {
        return 27;
    }

    @Override
    public boolean autoFills(Player player) {
        return true;
    }

    @Override
    public Map<Integer, IButton> getButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(11, new LookCloseButton());
        buttons.put(13, new ViewDistanceButton());
        buttons.put(15, new PermissionButton());
        buttons.put(17, new CooldownButton());
        buttons.put(19, new BackButton(new NPCEditorMenu(npc)));

        return buttons;
    }

    public class LookCloseButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.ENDER_EYE)
                    .displayName(CC.blend("Head Tracking", "&5", "&d", "&l"))
                    .lore(
                            "&7The npc turns to look at players",
                            "&7within " + (int) NPCTrackerTask.LOOK_DISTANCE + " blocks (each player sees",
                            "&7it looking at them).",
                            " ",
                            "&eStatus&7: " + (npc.isLookClose() ? "&aOn" : "&cOff"),
                            " ",
                            CC.blend("(( Click to toggle ))", "&5", "&d", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            npc.setLookClose(!npc.isLookClose());
            updateMenu(player, true);
        }
    }

    public class ViewDistanceButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            String current = npc.getViewDistance() <= 0 ? "Whole world" : (int) npc.getViewDistance() + " blocks";

            return new ItemFactory(Material.SPYGLASS)
                    .displayName(CC.blend("View Distance", "&3", "&b", "&l"))
                    .lore(
                            "&7Players further away than this",
                            "&7don't receive the npc at all.",
                            " ",
                            "&eCurrent&7: &f" + current,
                            " ",
                            CC.blend("(( Left click: +8 / Right click: -8 ))", "&3", "&b", "&o"),
                            CC.blend("(( Shift click for the whole world ))", "&3", "&b", "&o"),
                            CC.blend("(( Middle click to reset to " + (int) INPC.DEFAULT_VIEW_DISTANCE + " ))", "&3", "&b", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isShiftClick()) npc.setViewDistance(0);
            else if (clickType == ClickType.MIDDLE) npc.setViewDistance(INPC.DEFAULT_VIEW_DISTANCE);
            else {
                double current = npc.getViewDistance() <= 0 ? INPC.DEFAULT_VIEW_DISTANCE : npc.getViewDistance();
                npc.setViewDistance(Math.max(8, current + (clickType.isRightClick() ? -8 : 8)));
            }

            updateMenu(player, true);
        }
    }

    public class PermissionButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            String permission = npc.getClickPermission();

            return new ItemFactory(Material.TRIPWIRE_HOOK)
                    .displayName(CC.blend("Click Permission", "&6", "&e", "&l"))
                    .lore(
                            "&7Players need this permission for",
                            "&7the click actions to run.",
                            " ",
                            "&eCurrent&7: " + (permission.isEmpty() ? "&cNone" : "&f" + permission),
                            " ",
                            CC.blend("(( Left click to set ))", "&6", "&e", "&o"),
                            CC.blend("(( Right click to clear ))", "&4", "&c", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isRightClick()) {
                npc.setClickPermission("");
                updateMenu(player, true);
                return;
            }

            NPCPrompt.ask(player, "&aType the permission node.", new NPCBehaviorMenu(npc), response -> npc.setClickPermission(response.trim()));
        }
    }

    public class CooldownButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.CLOCK)
                    .displayName(CC.blend("Click Cooldown", "&2", "&a", "&l"))
                    .lore(
                            "&7How long a player has to wait",
                            "&7between clicks on this npc.",
                            " ",
                            "&eCurrent&7: &f" + (npc.getClickCooldown() / 1000.0D) + "s",
                            " ",
                            CC.blend("(( Left click: +0.5s / Right click: -0.5s ))", "&2", "&a", "&o"),
                            CC.blend("(( Shift click to type seconds ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isShiftClick()) {
                NPCPrompt.ask(player, "&aType the cooldown in seconds (e.g. 2.5).", new NPCBehaviorMenu(npc), response -> {
                    try {
                        npc.setClickCooldown((long) (Double.parseDouble(response.trim()) * 1000L));
                    } catch (NumberFormatException ignored) {
                        player.sendMessage(CC.translate("<blend:&4;&c>That isn't a number.</>"));
                    }
                });
                return;
            }

            npc.setClickCooldown(npc.getClickCooldown() + (clickType.isRightClick() ? -500L : 500L));
            updateMenu(player, true);
        }
    }

}
