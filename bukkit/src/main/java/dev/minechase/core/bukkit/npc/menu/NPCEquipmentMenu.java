package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.menu.button.BackButton;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shows the NPC's armor and held items. Click a slot while holding an item on your cursor
 * (or in your main hand) to copy it onto the NPC; right click a slot to clear it.
 * Your own items are never taken.
 */
@AllArgsConstructor
public class NPCEquipmentMenu extends IMenu {

    private final CustomNPC npc;

    @Override
    public String getTitle(Player player) {
        return npc.getName() + " Equipment";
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
    public boolean allowBottomInventoryClicks() {
        // lets staff pick an item up onto their cursor and drop it on a slot
        return true;
    }

    @Override
    public Map<Integer, IButton> getButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(11, new SlotButton(Slot.HELMET));
        buttons.put(12, new SlotButton(Slot.CHESTPLATE));
        buttons.put(13, new SlotButton(Slot.LEGGINGS));
        buttons.put(14, new SlotButton(Slot.BOOTS));
        buttons.put(16, new SlotButton(Slot.MAIN_HAND));
        buttons.put(17, new SlotButton(Slot.OFF_HAND));
        buttons.put(19, new BackButton(new NPCEditorMenu(npc)));
        buttons.put(22, new CopyAllButton());
        buttons.put(24, new ClearAllButton());

        return buttons;
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getType().isAir();
    }

    private static ItemStack copy(ItemStack stack) {
        return isEmpty(stack) ? null : stack.clone();
    }

    @AllArgsConstructor
    public enum Slot {
        HELMET("Helmet", Material.LEATHER_HELMET, true, 0),
        CHESTPLATE("Chestplate", Material.LEATHER_CHESTPLATE, true, 1),
        LEGGINGS("Leggings", Material.LEATHER_LEGGINGS, true, 2),
        BOOTS("Boots", Material.LEATHER_BOOTS, true, 3),
        MAIN_HAND("Main Hand", Material.WOODEN_SWORD, false, 0),
        OFF_HAND("Off Hand", Material.SHIELD, false, 1);

        private final String displayName;
        private final Material placeholder;
        private final boolean armor;
        private final int index;

        public ItemStack get(CustomNPC npc) {
            return this.armor ? npc.getEquipment()[this.index] : npc.getHeldItems()[this.index];
        }

        public void set(CustomNPC npc, ItemStack stack) {
            if (this.armor) npc.updateArmor(this.index, stack);
            else npc.updateHeldItem(this.index, stack);
        }
    }

    @AllArgsConstructor
    public class SlotButton extends IButton {

        private final Slot equipmentSlot;

        @Override
        public ItemStack getItem(Player player) {
            ItemStack current = this.equipmentSlot.get(npc);
            List<String> footer = List.of(
                    " ",
                    CC.blend("(( Click with an item on your cursor to set ))", "&3", "&b", "&o"),
                    CC.blend("(( or click to use your main hand item ))", "&3", "&b", "&o"),
                    CC.blend("(( Right click to clear ))", "&4", "&c", "&o")
            );

            if (isEmpty(current)) {
                List<String> lore = new ArrayList<>();
                lore.add("&7Nothing equipped.");
                lore.addAll(footer);

                return new ItemFactory(this.equipmentSlot.placeholder)
                        .displayName(CC.blend(this.equipmentSlot.displayName, "&3", "&b", "&l"))
                        .lore(lore)
                        .build();
            }

            return new ItemFactory(current.clone())
                    .addToLore(" ", "&3&l" + this.equipmentSlot.displayName)
                    .addToLore(footer.toArray(new String[0]))
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int clickedSlot) {
            if (clickType.isRightClick()) {
                this.equipmentSlot.set(npc, null);
                updateMenu(player, true);
                return;
            }

            ItemStack stack = !isEmpty(player.getItemOnCursor()) ? player.getItemOnCursor() : player.getInventory().getItemInMainHand();

            if (isEmpty(stack)) {
                player.sendMessage(CC.translate("<blend:&4;&c>Hold an item on your cursor or in your main hand first.</>"));
                return;
            }

            ItemStack single = stack.clone();
            single.setAmount(1);

            this.equipmentSlot.set(npc, single);
            updateMenu(player, true);
        }
    }

    public class CopyAllButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.ARMOR_STAND)
                    .displayName(CC.blend("Copy My Equipment", "&2", "&a", "&l"))
                    .lore(
                            "&7Copies your armor and held items",
                            "&7onto this npc.",
                            " ",
                            CC.blend("(( Click to copy ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            PlayerInventory inventory = player.getInventory();

            npc.getEquipment()[0] = copy(inventory.getHelmet());
            npc.getEquipment()[1] = copy(inventory.getChestplate());
            npc.getEquipment()[2] = copy(inventory.getLeggings());
            npc.getEquipment()[3] = copy(inventory.getBoots());
            npc.getHeldItems()[0] = copy(inventory.getItemInMainHand());
            npc.getHeldItems()[1] = copy(inventory.getItemInOffHand());
            npc.updateNPC();
            npc.save();

            player.sendMessage(CC.translate("<blend:&6;&e>Updated the '" + npc.getName() + "' npc equipment.</>"));
            updateMenu(player, true);
        }
    }

    public class ClearAllButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.LAVA_BUCKET)
                    .displayName(CC.blend("Clear Equipment", "&4", "&c", "&l"))
                    .lore(
                            "&7Removes every armor piece and",
                            "&7held item from this npc.",
                            " ",
                            CC.blend("(( Click to clear ))", "&4", "&c", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            for (int i = 0; i < 4; i++) npc.getEquipment()[i] = null;
            for (int i = 0; i < 2; i++) npc.getHeldItems()[i] = null;
            npc.updateNPC();
            npc.save();

            player.sendMessage(CC.translate("<blend:&4;&c>Cleared the '" + npc.getName() + "' npc equipment.</>"));
            updateMenu(player, true);
        }
    }

}
