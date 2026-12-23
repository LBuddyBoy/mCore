package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Subcommand;
import dev.lbuddyboy.commons.component.FancyBuilder;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.menu.server.FilterMenu;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

@CommandAlias("filter")
@CommandPermission("core.command.filter")
public class FilterCommand extends BaseCommand {

    @Subcommand("edit")
    public void edit(Player sender) {
        new FilterMenu().openMenu(sender);
    }

    @Subcommand("add")
    public void add(CommandSender sender, @Name("word") String word) {
        String filtered = word.toLowerCase();

        CorePlugin.getInstance().getChatHandler().addFilterWord(filtered).whenComplete((added, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "add", "'" + filtered + "' to the filter list", "Filter Error", throwable);
                return;
            }

            sender.sendMessage(CC.translate(added
                    ? "<blend:&2;&a>Added '" + filtered + "' to the filter list on every server.</>"
                    : "<blend:&4;&c>'" + filtered + "' is already filtered.</>"));
        });
    }

    @Subcommand("remove")
    public void remove(CommandSender sender, @Name("word") String word) {
        String filtered = word.toLowerCase();

        CorePlugin.getInstance().getChatHandler().removeFilterWord(filtered).whenComplete((removed, throwable) -> {
            if (throwable != null) {
                BackendCommandUtil.reportFailure(sender, "remove", "'" + filtered + "' from the filter list", "Filter Error", throwable);
                return;
            }

            sender.sendMessage(CC.translate(removed
                    ? "<blend:&2;&a>Removed '" + filtered + "' from the filter list on every server.</>"
                    : "<blend:&4;&c>'" + filtered + "' is not filtered.</>"));
        });
    }

    @Subcommand("list")
    public void list(CommandSender sender) {
        List<String> filter = CorePlugin.getInstance().getChatHandler().getFilterList();

        sender.sendMessage(CC.translate("<blend:&6;&e>&lFilter List</>"));

        if (filter.isEmpty()) {
            sender.sendMessage(CC.translate("&cNone"));
        } else {
            for (String word : filter) {
                new FancyBuilder("&e- " + word + " ")
                        .append("&c[Remove]")
                        .hover("&cClick to remove this from the filter.")
                        .click(ClickEvent.Action.RUN_COMMAND, "/filter remove " + word)
                        .send(sender);
            }
        }
    }

}
