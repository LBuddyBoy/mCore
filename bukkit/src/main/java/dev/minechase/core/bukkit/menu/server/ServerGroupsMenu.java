package dev.minechase.core.bukkit.menu.server;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ConversationBuilder;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.server.ServerGroups;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.packet.ServerGroupsPacket;
import dev.minechase.core.bukkit.packet.StaffMessagePacket;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.conversations.Prompt;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Picks a server's groups from the presets and every group already used by another server.
 */
@AllArgsConstructor
public class ServerGroupsMenu extends IPagedMenu {

    private final String serverName;

    @Override
    public String getPageTitle(Player player) {
        return "Groups: " + this.serverName;
    }

    // The server applies the change itself, so keep refreshing to show the result.
    @Override
    public boolean autoUpdating(Player player) {
        return true;
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (String group : ServerGroups.getAvailable()) {
            buttons.add(new GroupButton(group));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        buttons.put(1, new BackButton(() -> new ServerManageMenu(this.serverName)));
        buttons.put(5, new AddButton());

        return buttons;
    }

    private List<String> getGroups() {
        CoreServer server = CorePlugin.getInstance().getServerHandler().getServer(this.serverName);

        return server == null ? new ArrayList<>() : ServerGroups.normalize(server.getGroups());
    }

    private void setGroup(Player player, String group, boolean enabled) {
        CoreServer server = CorePlugin.getInstance().getServerHandler().getServer(this.serverName);

        if (!ServerManageMenu.canControl(player, server, CoreConstants.SERVER_GROUPS_PERM)) return;

        List<String> groups = this.getGroups();

        if (enabled == groups.contains(group)) return;

        if (enabled) {
            groups.add(group);
        } else {
            groups.remove(group);
        }

        new ServerGroupsPacket(this.serverName, groups).send();
        new StaffMessagePacket(CC.translate("<blend:&3;&b>[Server Handler]</>&a " + player.getName() + (enabled ? " added " : " removed ")
                + this.serverName + (enabled ? " to" : " from") + " the '" + group + "' group!")).send();
    }

    @AllArgsConstructor
    public class GroupButton extends IButton {

        private final String group;

        @Override
        public ItemStack getItem(Player player) {
            boolean active = getGroups().contains(this.group);
            String action = this.group.equals(ServerGroups.GLOBAL) && active
                    ? "&7Every server stays in this group."
                    : active ? "&cClick to remove this group." : "&aClick to add this group.";

            return new ItemFactory(active ? Material.LIME_BANNER : Material.GRAY_BANNER)
                    .displayName((active ? "&a&l" : "&7&l") + this.group)
                    .lore(action)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            boolean active = getGroups().contains(this.group);

            // Without GLOBAL, every network-wide rank would stop working on the server.
            if (active && this.group.equals(ServerGroups.GLOBAL)) {
                player.sendMessage(CC.translate("<blend:&4;&c>Every server needs the GLOBAL group.</>"));
                return;
            }

            setGroup(player, this.group, !active);
        }

    }

    public class AddButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.LIME_DYE)
                    .displayName("&a&lNew Group")
                    .lore("&7Adds this server to a new group.", "&7Other servers can then pick it too.")
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            player.closeInventory();
            player.beginConversation(new ConversationBuilder(player)
                    .stringPrompt("&aType the name of the new group, or 'cancel' to stop.", (context, response) -> {
                        Tasks.run(() -> {
                            // Commas separate scopes in commands, so a group name can't contain one.
                            if (response.contains(",") || response.contains(" ")) {
                                player.sendMessage(CC.translate("<blend:&4;&c>Group names can't contain spaces or commas.</>"));
                            } else if (!response.isBlank() && !response.equalsIgnoreCase("cancel")) {
                                setGroup(player, ServerGroups.normalize(response), true);
                            }

                            new ServerGroupsMenu(serverName).openMenu(player);
                        });
                        return Prompt.END_OF_CONVERSATION;
                    })
                    .echo(false)
                    .build());
        }

    }

}
