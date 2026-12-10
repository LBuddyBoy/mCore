package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.component.FancyBuilder;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.FancyPagedItem;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@CommandAlias("block|ignore")
public class BlockCommand extends BaseCommand {

    @Subcommand("add")
    @CommandCompletion("@players")
    public void add(Player sender, @Name("player") AsyncCorePlayer target) {

        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());

        target.getUUID().whenCompleteExcept(targetUUID -> {
            if (user.getBlockedPlayers().contains(targetUUID)) {
                sender.sendMessage(CC.translate("&cYou already have that player blocked."));
                return;
            }

            user.getBlockedPlayers().add(targetUUID);
            user.save();
            sender.sendMessage(CC.translate("&a[Messages]&f You will &cno longer&f receive messages from " + target.getName() + "."));
        }, (throwable -> sender.sendMessage(CC.translate("<blend:&4;&c>No player with the name '" + target.getName() + "' exists.</>"))));

    }

    @Subcommand("remove")
    @CommandCompletion("@blocked-players")
    public void remove(Player sender, @Name("player") AsyncCorePlayer target) {
        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());

        target.getUUID().whenCompleteExcept(targetUUID -> {
            if (!user.getBlockedPlayers().contains(targetUUID)) {
                sender.sendMessage(CC.translate("&cYou do not have that player blocked."));
                return;
            }

            user.getBlockedPlayers().remove(targetUUID);
            user.save();
            sender.sendMessage(CC.translate("&a[Messages]&f You can &anow&f receive messages from " + target.getName() + "."));
        }, (throwable -> sender.sendMessage(CC.translate("<blend:&4;&c>No player with the name '" + target.getName() + "' exists.</>"))));
    }

    @Subcommand("list")
    public void list(Player sender, @Name("page") @Optional Integer page) {
        if (page == null) page = 1;

        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());
        List<FancyBuilder> messages = new ArrayList<>();

        for (UUID player : user.getBlockedPlayers()) {
            String name = CommonsAPI.getInstance().getUUIDCache().getName(player);
            FancyBuilder message = new FancyBuilder(CC.translate("&7- " + name + " "));

            messages.add(message
                    .append("&c[Remove]")
                    .hover("&7Click to remove " + name + " from your blocked list.")
                    .click(ClickEvent.Action.RUN_COMMAND, "/block remove " + name)
            );
        }

        FancyPagedItem item = new FancyPagedItem(messages, Arrays.asList(
                "&7" + CC.LONG_LINE,
                "&6&lBlocked Players &7(" + messages.size() + ") - Page " + page + "/" + ((messages.size() / 10) + 1),
                "&7" + CC.LONG_LINE
        ), 10);

        item.send(sender, page);

        if (messages.isEmpty()) {
            sender.sendMessage(CC.translate("&7You do not have any people blocked."));
        }

        sender.sendMessage(CC.translate("&7" + CC.LONG_LINE));

    }

}
