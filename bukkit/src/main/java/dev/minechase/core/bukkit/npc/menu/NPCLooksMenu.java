package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.bukkit.npc.model.NPCLooks;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Pose, glow (and its color), scale, skin layers and hologram height.
 */
@AllArgsConstructor
public class NPCLooksMenu extends IMenu {

    private final CustomNPC npc;

    @Override
    public String getTitle(Player player) {
        return npc.getName() + " Looks";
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

        buttons.put(11, new PoseButton());
        buttons.put(12, new GlowButton());
        buttons.put(13, new ScaleButton());
        buttons.put(15, new SkinLayersButton());
        buttons.put(16, new HologramHeightButton());
        buttons.put(19, new BackButton(new NPCEditorMenu(npc)));

        return buttons;
    }

    private NPCLooks looks() {
        return npc.getLooks();
    }

    private void changed(Player player) {
        npc.updateLooks();
        updateMenu(player, true);
    }

    public class PoseButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.ARMOR_STAND)
                    .displayName(CC.blend("Pose", "&6", "&e", "&l"))
                    .lore(
                            "&eCurrent&7: &f" + looks().getPose().getDisplayName(),
                            " ",
                            CC.blend("(( Click to cycle ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            looks().setPose(looks().getPose().next());
            changed(player);
        }
    }

    public class GlowButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            NPCLooks.GlowColor color = looks().getGlowColor();

            return new ItemFactory(looks().isGlowing() ? color.getIcon() : Material.GRAY_DYE)
                    .displayName(CC.blend("Glowing", "&5", "&d", "&l"))
                    .lore(
                            "&eGlowing&7: " + (looks().isGlowing() ? "&aOn" : "&cOff"),
                            "&eColor&7: " + color.getColorCode() + color.getDisplayName(),
                            " ",
                            CC.blend("(( Left click to toggle ))", "&5", "&d", "&o"),
                            CC.blend("(( Right click to change the color ))", "&5", "&d", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isRightClick()) {
                looks().setGlowColor(looks().getGlowColor().next());
                looks().setGlowing(true);
            } else {
                looks().setGlowing(!looks().isGlowing());
            }

            changed(player);
        }
    }

    public class ScaleButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.SLIME_BLOCK)
                    .displayName(CC.blend("Size", "&2", "&a", "&l"))
                    .lore(
                            "&eScale&7: &f" + looks().getScale() + "x",
                            "&7(" + NPCLooks.MIN_SCALE + "x - " + NPCLooks.MAX_SCALE + "x)",
                            " ",
                            CC.blend("(( Left click: +0.1 / Right click: -0.1 ))", "&2", "&a", "&o"),
                            CC.blend("(( Shift click to type a size ))", "&2", "&a", "&o"),
                            CC.blend("(( Middle click to reset ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isShiftClick()) {
                NPCPrompt.ask(player, "&aType the size (e.g. 1.5).", new NPCLooksMenu(npc), response -> {
                    try {
                        looks().setScale(Double.parseDouble(response.trim()));
                        npc.updateLooks();
                    } catch (NumberFormatException ignored) {
                        player.sendMessage(CC.translate("<blend:&4;&c>That isn't a number.</>"));
                    }
                });
                return;
            }

            if (clickType == ClickType.MIDDLE) looks().setScale(1.0D);
            else looks().setScale(looks().getScale() + (clickType.isRightClick() ? -0.1D : 0.1D));

            changed(player);
        }
    }

    public class SkinLayersButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.LEATHER_HELMET)
                    .displayName(CC.blend("Skin Layers", "&3", "&b", "&l"))
                    .lore(
                            "&7Shows the outer layer of the skin",
                            "&7(hat, jacket, sleeves, pants).",
                            " ",
                            "&eStatus&7: " + (looks().isSkinLayers() ? "&aShown" : "&cHidden"),
                            " ",
                            CC.blend("(( Click to toggle ))", "&3", "&b", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            looks().setSkinLayers(!looks().isSkinLayers());
            changed(player);
        }
    }

    public class HologramHeightButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.LADDER)
                    .displayName(CC.blend("Hologram Height", "&6", "&e", "&l"))
                    .lore(
                            "&eOffset&7: &f" + looks().getHologramHeight() + " blocks",
                            " ",
                            CC.blend("(( Left click: up 0.1 / Right click: down 0.1 ))", "&6", "&e", "&o"),
                            CC.blend("(( Middle click to reset ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType == ClickType.MIDDLE) looks().setHologramHeight(0.0D);
            else looks().setHologramHeight(looks().getHologramHeight() + (clickType.isRightClick() ? -0.1D : 0.1D));

            changed(player);
        }
    }

}
