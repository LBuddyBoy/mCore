package dev.minechase.core.bukkit.menu.server;

import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.paged.IPagedMenu;
import dev.lbuddyboy.commons.util.ConversationBuilder;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.bukkit.CorePlugin;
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
 * Edits the chat filter, which is one list for every server. Changes go through /filter, so they save,
 * check permissions and report errors the same way.
 */
public class FilterMenu extends IPagedMenu {

    @Override
    public String getPageTitle(Player player) {
        return "Chat Filter: All Servers";
    }

    // Saving happens in the background, so keep refreshing to show the result.
    @Override
    public boolean autoUpdating(Player player) {
        return true;
    }

    @Override
    public List<IButton> getPageButtons(Player player) {
        List<IButton> buttons = new ArrayList<>();

        for (String word : new ArrayList<>(CorePlugin.getInstance().getChatHandler().getFilterList())) {
            buttons.add(new WordButton(word));
        }

        return buttons;
    }

    @Override
    public Map<Integer, IButton> getGlobalButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();

        // /filter edit also opens this menu, for staff who may not have access to /servers.
        if (player.hasPermission("core.command.servers")) buttons.put(1, new BackButton(ServersMenu::new));
        buttons.put(5, new AddButton());

        return buttons;
    }

    @AllArgsConstructor
    public static class WordButton extends IButton {

        private final String word;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.PAPER)
                    .displayName("&e" + this.word)
                    .lore("&cClick to remove this word on every server.")
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            player.performCommand("filter remove " + this.word);
        }

    }

    public static class AddButton extends IButton {

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.LIME_DYE)
                    .displayName("&a&lAdd Word")
                    .lore("&7Filters a word on every server.")
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            player.closeInventory();
            player.beginConversation(new ConversationBuilder(player)
                    .stringPrompt("&aType the word to filter on every server, or 'cancel' to stop.", (context, response) -> {
                        Tasks.run(() -> {
                            if (!response.equalsIgnoreCase("cancel")) player.performCommand("filter add " + response);

                            new FilterMenu().openMenu(player);
                        });
                        return Prompt.END_OF_CONVERSATION;
                    })
                    .echo(false)
                    .build());
        }

    }

}
