package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.skin.NPCSkinPresets;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import dev.minechase.core.bukkit.npc.util.NPCSkinUtil;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Skin picker: presets from npc-skins.yml plus player name / mineskin url / own skin options.
 */
@AllArgsConstructor
public class NPCSkinMenu extends IPagedMenu {

    private final CustomNPC npc;

    @Override
    public String getPageTitle(Player player) {
        return npc.getName() + " Skin";
    }

    private NPCSkinPresets presets() {
        return CorePlugin.getInstance().getNpcHandler().getSkinPresets();
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (NPCSkinPresets.Preset preset : presets().getPresets()) {
            buttons.add(new PresetButton(preset));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(1, new BackButton(new NPCEditorMenu(npc)));
        buttons.put(3, new PlayerNameButton());
        buttons.put(4, new MineSkinButton());
        buttons.put(6, new OwnSkinButton());
        buttons.put(7, new SavePresetButton());

        return buttons;
    }

    @AllArgsConstructor
    public class PresetButton extends IButton {

        private final NPCSkinPresets.Preset preset;

        @Override
        public ItemStack getItem(Player player) {
            ItemFactory factory = preset.isResolved() ? new ItemFactory(preset.getTexture()) : new ItemFactory(Material.PLAYER_HEAD);

            return factory
                    .displayName(CC.blend(preset.getDisplayName(), "&6", "&e", "&l"))
                    .lore(
                            "&7Skin preset" + (preset.getMineskin().isEmpty() ? "" : " &8(mineskin " + preset.getMineskin().substring(0, Math.min(8, preset.getMineskin().length())) + ")"),
                            " ",
                            CC.blend("(( Click to apply ))", "&6", "&e", "&o"),
                            CC.blend("(( Shift right click to delete the preset ))", "&4", "&c", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType == ClickType.SHIFT_RIGHT) {
                presets().remove(preset);
                player.sendMessage(CC.translate("<blend:&4;&c>Deleted the '" + preset.getDisplayName() + "' skin preset.</>"));
                updateMenu(player, true);
                return;
            }

            if (!preset.isResolved()) player.sendMessage(CC.translate("<blend:&6;&e>Fetching the '" + preset.getDisplayName() + "' skin from mineskin...</>"));

            presets().resolve(preset).whenComplete((resolved, throwable) -> Tasks.run(() -> {
                if (throwable != null || !resolved.isResolved()) {
                    if (throwable != null) throwable.printStackTrace();
                    player.sendMessage(CC.translate("<blend:&4;&c>Couldn't load the '" + preset.getDisplayName() + "' skin from mineskin.</>"));
                    return;
                }

                npc.setSkin(resolved.getTexture(), resolved.getSignature());
                player.sendMessage(CC.translate("<blend:&2;&a>The '" + npc.getName() + "' npc now wears the " + preset.getDisplayName() + " skin.</>"));
                if (player.isOnline()) updateMenu(player, true);
            }));
        }
    }

    public class PlayerNameButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.NAME_TAG)
                    .displayName(CC.blend("Player's Skin", "&3", "&b", "&l"))
                    .lore(
                            "&7Use the skin of any Minecraft",
                            "&7account by typing its name.",
                            " ",
                            CC.blend("(( Click to type a name ))", "&3", "&b", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aType the Minecraft username whose skin to use.", null, response -> {
                NPCSkinUtil.applyPlayerNameSkin(player, npc, response.trim());
                new NPCSkinMenu(npc).openMenu(player);
            });
        }
    }

    public class MineSkinButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.PAINTING)
                    .displayName(CC.blend("Mineskin URL", "&6", "&e", "&l"))
                    .lore(
                            "&7Paste a mineskin.org link or id.",
                            " ",
                            CC.blend("(( Click to paste a url ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aPaste a mineskin.org url (e.g. https://minesk.in/<id>).", new NPCSkinMenu(npc),
                    response -> NPCSkinUtil.applyMineSkin(player, npc, response));
        }
    }

    public class OwnSkinButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(player.getUniqueId())
                    .displayName(CC.blend("Your Skin", "&2", "&a", "&l"))
                    .lore(
                            "&7Copies the skin you're wearing.",
                            " ",
                            CC.blend("(( Click to copy ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (NPCSkinUtil.applyPlayerSkin(player, npc)) {
                player.sendMessage(CC.translate("<blend:&2;&a>The '" + npc.getName() + "' npc now wears your skin.</>"));
            } else {
                player.sendMessage(CC.translate("<blend:&4;&c>Couldn't read your skin (no signed textures on your profile).</>"));
            }
        }
    }

    public class SavePresetButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.WRITABLE_BOOK)
                    .displayName(CC.blend("Save As Preset", "&5", "&d", "&l"))
                    .lore(
                            "&7Saves this npc's current skin as",
                            "&7a preset for other npcs.",
                            " ",
                            CC.blend("(( Click to save ))", "&5", "&d", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aType a name for the preset.", new NPCSkinMenu(npc), response -> {
                String name = response.trim();

                if (name.isEmpty() || name.length() > 32) {
                    player.sendMessage(CC.translate("<blend:&4;&c>Preset names must be 1-32 characters.</>"));
                    return;
                }

                if (presets().exists(NPCSkinPresets.toId(name))) {
                    player.sendMessage(CC.translate("<blend:&4;&c>There's already a preset called '" + name + "'.</>"));
                    return;
                }

                presets().add(name, npc.getSkinTexture(), npc.getSkinSignature());
                player.sendMessage(CC.translate("<blend:&2;&a>Saved the '" + name + "' skin preset.</>"));
            });
        }
    }

}
