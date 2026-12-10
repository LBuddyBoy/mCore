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
        if (!this.npc.isSpawned() || this.npc.getHologram() == null) {
            player.sendMessage(CC.translate("<blend:&4;&c>The '" + this.npc.getName() + "' npc isn't spawned (is the '" + this.npc.getWorld() + "' world loaded?).</>"));
            return;
        }

        if (!CorePlugin.getInstance().getNpcHandler().getNpcs().containsKey(this.npc.getName())) {
            player.sendMessage(CC.translate("<blend:&4;&c>The '" + this.npc.getName() + "' npc no longer exists.</>"));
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
        return 27;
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
        buttons.put(14, new CommandButton());
        buttons.put(15, new HologramButton());
        buttons.put(16, new EquipmentButton());
        buttons.put(17, new DeleteButton());
        buttons.put(19, new BackButton(new NPCListMenu()));

        return buttons;
    }

    private String commandText() {
        String command = this.npc.getRightClickCommand();

        return command == null || command.isEmpty() ? "&cNone" : "&f/" + command;
    }

    public class InfoButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(npc.getSkinTexture())
                    .displayName(CC.blend(npc.getName(), "&6", "&e", "&l"))
                    .lore(
                            "&eWorld&7: &f" + npc.getWorld(),
                            "&eLocation&7: &f" + LocationUtils.toString(npc.getSpawnLocation()),
                            "&eCommand&7: " + commandText(),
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
                            "&7Changes the skin this npc wears.",
                            " ",
                            CC.blend("(( Left click to set a mineskin.org url ))", "&6", "&e", "&o"),
                            CC.blend("(( Right click to copy your own skin ))", "&6", "&e", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isRightClick()) {
                if (NPCSkinUtil.applyPlayerSkin(player, npc)) {
                    player.sendMessage(CC.translate("<blend:&2;&a>The '" + npc.getName() + "' npc now wears your skin.</>"));
                } else {
                    player.sendMessage(CC.translate("<blend:&4;&c>Couldn't read your skin (no signed textures on your profile).</>"));
                }

                updateMenu(player, true);
                return;
            }

            NPCPrompt.ask(player, "&aPaste a mineskin.org url (e.g. https://minesk.in/<id>).", NPCEditorMenu.this,
                    response -> NPCSkinUtil.applyMineSkin(player, npc, response));
        }
    }

    public class CommandButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.COMMAND_BLOCK)
                    .displayName(CC.blend("Click Command", "&2", "&a", "&l"))
                    .lore(
                            "&7The command a player runs when they",
                            "&7right click this npc. Use &f%player% &7for",
                            "&7the clicking player's name.",
                            " ",
                            "&eCurrent&7: " + commandText(),
                            " ",
                            CC.blend("(( Left click to set ))", "&2", "&a", "&o"),
                            CC.blend("(( Right click to clear ))", "&4", "&c", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isRightClick()) {
                npc.setRightClickCommand("");
                player.sendMessage(CC.translate("<blend:&4;&c>Cleared the '" + npc.getName() + "' npc right click command.</>"));
                updateMenu(player, true);
                return;
            }

            NPCPrompt.ask(player, "&aType the command to run (without the /).", NPCEditorMenu.this, response -> {
                String command = response.startsWith("/") ? response.substring(1) : response;

                npc.setRightClickCommand(command);
                player.sendMessage(CC.translate("<blend:&2;&a>Updated the '" + npc.getName() + "' npc right click command.</>"));
            });
        }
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
