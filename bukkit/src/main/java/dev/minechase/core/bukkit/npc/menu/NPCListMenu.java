package dev.minechase.core.bukkit.npc.menu;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.LocationUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.npc.model.INPC;
import dev.minechase.core.bukkit.npc.model.impl.CustomNPC;
import dev.minechase.core.bukkit.npc.util.NPCPrompt;
import lombok.AllArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Lists every saved (config backed) NPC. Opened with /npc editor.
 */
public class NPCListMenu extends IPagedMenu {

    @Override
    public String getPageTitle(Player player) {
        return "NPC Editor";
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        CorePlugin.getInstance().getNpcHandler().getNpcs().values().stream()
                .filter(npc -> npc instanceof CustomNPC)
                .map(npc -> (CustomNPC) npc)
                .sorted(Comparator.comparing(INPC::getName))
                .forEach(npc -> buttons.add(new NPCButton(npc)));

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(5, new CreateButton());

        return buttons;
    }

    /**
     * Checked before touching {@link CustomNPC#getSpawnLocation()}, which caches its location on first call
     * (calling it while the world is unloaded would cache a location without a world).
     */
    public static boolean isLoaded(CustomNPC npc) {
        return Bukkit.getWorld(npc.getWorld()) != null;
    }

    /**
     * Checks a name for a new npc (create, clone, rename) and tells the player what's wrong with it.
     */
    public static boolean validateNewName(Player player, String name) {
        if (!name.matches("[a-z0-9_-]{1,32}")) {
            player.sendMessage(CC.translate("<blend:&4;&c>Npc names can only contain letters, numbers, '_' and '-'.</>"));
            return false;
        }

        if (CorePlugin.getInstance().getNpcHandler().getNpcs().containsKey(name)) {
            player.sendMessage(CC.translate("&cThere's already a npc under the name '" + name + "'"));
            return false;
        }

        return true;
    }

    @AllArgsConstructor
    public class NPCButton extends IButton {

        private final CustomNPC npc;

        @Override
        public ItemStack getItem(Player player) {
            List<String> lore = new ArrayList<>();

            lore.add("&eWorld&7: &f" + npc.getWorld());
            lore.add("&eLocation&7: &f" + (isLoaded(npc) ? LocationUtils.toString(npc.getSpawnLocation()) : "&cWorld not loaded"));
            lore.add("&eHologram Lines&7: &f" + npc.getHologramLines().size());
            lore.add("&eClick Actions&7: &f" + npc.getActions().size());
            if (!npc.isSpawned()) lore.add("&cNot spawned (world not loaded)");
            lore.add(" ");
            lore.add(CC.blend("(( Left click to edit ))", "&6", "&e", "&o"));
            lore.add(CC.blend("(( Right click to teleport ))", "&5", "&d", "&o"));

            return new ItemFactory(npc.getSkinTexture())
                    .displayName(CC.blend(npc.getName(), "&6", "&e", "&l"))
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (clickType.isRightClick()) {
                if (!isLoaded(npc)) {
                    player.sendMessage(CC.translate("<blend:&4;&c>That npc's world isn't loaded.</>"));
                    return;
                }

                player.closeInventory();
                player.teleport(npc.getSpawnLocation());
                return;
            }

            new NPCEditorMenu(npc).openMenu(player);
        }
    }

    public class CreateButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.EMERALD)
                    .displayName(CC.blend("Create NPC", "&2", "&a", "&l"))
                    .lore(
                            "&7Creates a new npc at your location.",
                            " ",
                            CC.blend("(( Click to create ))", "&2", "&a", "&o")
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            NPCPrompt.ask(player, "&aType the name of the new npc.", null, response -> {
                String name = response.toLowerCase().trim();

                if (!validateNewName(player, name)) {
                    new NPCListMenu().openMenu(player);
                    return;
                }

                CustomNPC npc = new CustomNPC(name, player.getLocation());
                player.sendMessage(CC.translate("<blend:&2;&a>Created a new npc with the name '" + name + "'</>"));
                new NPCEditorMenu(npc).openMenu(player);
            });
        }
    }

}
