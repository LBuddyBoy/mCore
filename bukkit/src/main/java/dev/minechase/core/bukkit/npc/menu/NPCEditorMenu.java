package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.menu.impl.ConfirmMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.LocationUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import dev.minechase.core.bukkit.npc.util.NPCSkinUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Main editor for a single NPC: location, skin, click command, hologram, equipment and deletion.
 */
public class NPCEditorMenu extends IMenu {

    private final CustomNPC npc;

    public NPCEditorMenu(CustomNPC npc) {
        this.npc = npc;
    }

    /**
     * Opens the editor, or explains why it can't (the npc only exists in memory once its world is loaded).
     */
    @Override
    public void openMenu(Player player) {
        if (!CorePlugin.getInstance().getNpcHandler().getNpcs().containsKey(this.npc.getName())) {
            player.sendMessage(CC.translate("<blend:&4;&c>The '" + this.npc.getName() + "' npc no longer exists.</>"));
            return;
        }

        if (!this.npc.isSpawned() || this.npc.getHologram() == null) {
            // its world isn't loaded, so it can't be edited; still let staff clean it up
            player.sendMessage(CC.translate("<blend:&4;&c>The '" + this.npc.getName() + "' npc isn't spawned (the '" + this.npc.getWorld() + "' world isn't loaded). You can still delete it.</>"));
            new ConfirmMenu("Delete " + this.npc.getName() + "?", accepter -> {
                this.npc.delete();
                accepter.sendMessage(CC.translate("<blend:&4;&c>Deleted the '" + this.npc.getName() + "' npc.</>"));
                new NPCListMenu().openMenu(accepter);
            }, denier -> new NPCListMenu().openMenu(denier)).openMenu(player);
            return;
        }

        super.openMenu(player);
    }

    @Override
    public String getTitle(Player player) {
        return "Editing " + this.npc.getName();
    }

    @Override
    public int getSize(Player player) {
        return 36;
    }

    @Override
    public boolean autoFills(Player player) {
        return true;
    }

    @Override
    public Map<Integer, IButton> getButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(5, new InfoButton());
        buttons.put(11, new TeleportButton());
        buttons.put(12, new MoveButton());
        buttons.put(13, new SkinButton());
        buttons.put(14, new ActionsButton());
        buttons.put(15, new HologramButton());
        buttons.put(16, new EquipmentButton());
        buttons.put(17, new LooksButton());
        buttons.put(21, new BehaviorButton());
        buttons.put(23, new CloneButton());
        buttons.put(24, new RenameButton());
        buttons.put(25, new DeleteButton());
        buttons.put(28, new BackButton(new NPCListMenu()));

        return buttons;
    }

    private String actionsText() {
        int actions = this.npc.getActions().size();

        return actions == 0 ? "&cNone" : "&f" + actions;
    }

    public class InfoButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(npc.getSkinTexture())
                    .displayName(CC.blend(npc.getName(), "&6", "&e", "&l"))
                    .lore(
                            "&eWorld&7: &f" + npc.getWorld(),
                            "&eLocation&7: &f" + LocationUtils.toString(npc.getSpawnLocation()),
                            "&eClick Actions&7: " + actionsText(),
                            "&eHologram Lines&7: &f" + npc.getHologram().getLines().size()
                    )
                    .build();
        }
    }

    public class TeleportButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.ENDER_PEARL)
                    .displayName(CC.blend("Teleport", "&5", "&d", "&l"))
                    .lore(
                            "&7Teleports you to this npc.",
                            " ",
                            CC.blend("(( Click to teleport ))", "&5", "&d", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            player.closeInventory();
            player.teleport(npc.getSpawnLocation());
        }
    }

    public class MoveButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.COMPASS)
                    .displayName(CC.blend("Location", "&3", "&b", "&l"))
                    .lore(
                            "&eCurrent&7: &f" + LocationUtils.toString(npc.getSpawnLocation()),
                            " ",
                            CC.blend("(( Left click to move it to you ))", "&3", "&b", "&o"),
                            CC.blend("(( Right click to center it on its block ))", "&3", "&b", "&o"),
                            CC.blend("(( Shift click to make it face you ))", "&3", "&b", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            Location location;

            if (clickType.isShiftClick()) {
                location = npc.getSpawnLocation().clone();

                if (!player.getWorld().equals(location.getWorld())) {
                    player.sendMessage(CC.translate("<blend:&4;&c>You need to be in the same world as the npc.</>"));
                    return;
                }

                location.setDirection(player.getEyeLocation().toVector().subtract(location.clone().add(0, 1.62, 0).toVector()));
                player.sendMessage(CC.translate("<blend:&2;&a>The '" + npc.getName() + "' npc now faces you.</>"));
            } else if (clickType.isRightClick()) {
                location = npc.getSpawnLocation().clone();
                location.setX(location.getBlockX() + 0.5D);
                location.setZ(location.getBlockZ() + 0.5D);
                player.sendMessage(CC.translate("<blend:&2;&a>Centered the '" + npc.getName() + "' npc to the center of the block.</>"));
            } else {
                location = player.getLocation();
                player.sendMessage(CC.translate("<blend:&5;&d>Moved the '" + npc.getName() + "' npc to your location.</>"));
            }

            npc.teleport(location);
            updateMenu(player, true);
        }
    }

    public class SkinButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(npc.getSkinTexture())
                    .displayName(CC.blend("Skin", "&6", "&e", "&l"))
                    .lore(
                            "&7Pick a preset, use a player's skin,",
                            "&7a mineskin.org url or your own skin.",
                            " ",
                            CC.blend("(( Click to change ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new NPCSkinMenu(npc).openMenu(player);
        }
    }

    public class ActionsButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.COMMAND_BLOCK)
                    .displayName(CC.blend("Click Actions", "&2", "&a", "&l"))
                    .lore(
                            "&7Commands, messages and server",
                            "&7sends that run when a player",
                            "&7clicks this npc.",
                            " ",
                            "&eActions&7: " + actionsText(),
                            " ",
                            CC.blend("(( Click to edit ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new NPCActionsMenu(npc).openMenu(player);
        }
    }

    public class LooksButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.GLOW_INK_SAC)
                    .displayName(CC.blend("Looks", "&5", "&d", "&l"))
                    .lore(
                            "&7Pose, glowing, size, skin layers",
                            "&7and hologram height.",
                            " ",
                            CC.blend("(( Click to edit ))", "&5", "&d", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new NPCLooksMenu(npc).openMenu(player);
        }
    }

    public class BehaviorButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.REPEATER)
                    .displayName(CC.blend("Behavior", "&3", "&b", "&l"))
                    .lore(
                            "&7Head tracking, view distance,",
                            "&7click permission and cooldown.",
                            " ",
                            CC.blend("(( Click to edit ))", "&3", "&b", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new NPCBehaviorMenu(npc).openMenu(player);
        }
    }

    public class CloneButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.SLIME_BALL)
                    .displayName(CC.blend("Clone", "&2", "&a", "&l"))
                    .lore(
                            "&7Creates a copy of this npc (skin,",
                            "&7gear, hologram, actions and settings)",
                            "&7at your location.",
                            " ",
                            CC.blend("(( Click to clone ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aType the name of the copy.", null, response -> {
                String name = response.toLowerCase().trim();

                if (!NPCListMenu.validateNewName(player, name)) {
                    new NPCEditorMenu(npc).openMenu(player);
                    return;
                }

                CustomNPC copy = new CustomNPC(name, player.getLocation());
                copy.copyFrom(npc);

                player.sendMessage(CC.translate("<blend:&2;&a>Cloned '" + npc.getName() + "' as '" + name + "'.</>"));
                new NPCEditorMenu(copy).openMenu(player);
            });
        }
    }

    public class RenameButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.NAME_TAG)
                    .displayName(CC.blend("Rename", "&6", "&e", "&l"))
                    .lore(
                            "&7Changes this npc's id (used in",
                            "&7commands and its file name).",
                            " ",
                            CC.blend("(( Click to rename ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aType the new name.", null, response -> {
                String name = response.toLowerCase().trim();

                if (!NPCListMenu.validateNewName(player, name)) {
                    new NPCEditorMenu(npc).openMenu(player);
                    return;
                }

                CustomNPC renamed = rename(npc, name);

                player.sendMessage(CC.translate("<blend:&2;&a>Renamed '" + npc.getName() + "' to '" + name + "'.</>"));
                new NPCEditorMenu(renamed).openMenu(player);
            });
        }
    }

    /**
     * Npc names are their file names, so a rename is a copy at the same spot followed by deleting the original.
     */
    public static CustomNPC rename(CustomNPC npc, String newName) {
        CustomNPC renamed = new CustomNPC(newName, npc.getSpawnLocation().clone());

        renamed.copyFrom(npc);
        npc.delete();

        return renamed;
    }

    public class HologramButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.NAME_TAG)
                    .displayName(CC.blend("Hologram", "&6", "&e", "&l"))
                    .lore(
                            "&7Add, edit, remove and reorder the",
                            "&7lines floating above this npc.",
                            " ",
                            "&eLines&7: &f" + npc.getHologram().getLines().size(),
                            " ",
                            CC.blend("(( Click to edit ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new NPCHologramMenu(npc).openMenu(player);
        }
    }

    public class EquipmentButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.DIAMOND_CHESTPLATE)
                    .displayName(CC.blend("Equipment", "&3", "&b", "&l"))
                    .lore(
                            "&7Set the armor and held items",
                            "&7this npc shows.",
                            " ",
                            CC.blend("(( Click to edit ))", "&3", "&b", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new NPCEquipmentMenu(npc).openMenu(player);
        }
    }

    public class DeleteButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.BARRIER)
                    .displayName(CC.blend("Delete", "&4", "&c", "&l"))
                    .lore(
                            "&7Permanently deletes this npc.",
                            " ",
                            CC.blend("(( Click to delete ))", "&4", "&c", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            new ConfirmMenu("Delete " + npc.getName() + "?", accepter -> {
                npc.delete();
                accepter.sendMessage(CC.translate("<blend:&4;&c>Deleted the '" + npc.getName() + "' npc.</>"));
                new NPCListMenu().openMenu(accepter);
            }, denier -> new NPCEditorMenu(npc).openMenu(denier)).openMenu(player);
        }
    }

}
