package dev.minechase.core.bukkit.npc.util;

import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ConversationBuilder;
import dev.lbuddyboy.commons.util.Tasks;
import org.bukkit.conversations.Prompt;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * Closes the current menu, asks the player to type something in chat and then reopens the menu.
 * Typing 'cancel' aborts and reopens the menu without running the callback.
 */
public final class NPCPrompt {

    private NPCPrompt() {
    }

    public static void ask(Player player, String question, IMenu reopen, Consumer<String> callback) {
        player.closeInventory();
        player.beginConversation(new ConversationBuilder(player).stringPrompt(
                CC.translate(question + " &7(Type 'cancel' to stop)"),
                (ctx, response) -> {
                    Tasks.run(() -> {
                        if (response.equalsIgnoreCase("cancel")) {
                            player.sendMessage(CC.translate("&cProcess cancelled."));
                        } else {
                            callback.accept(response);
                        }

                        if (reopen != null && player.isOnline()) reopen.openMenu(player);
                    });

                    return Prompt.END_OF_CONVERSATION;
                }
        ).build());
    }

}
