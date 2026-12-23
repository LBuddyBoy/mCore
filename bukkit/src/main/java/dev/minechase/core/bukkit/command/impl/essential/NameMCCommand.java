package dev.minechase.core.bukkit.command.impl.essential;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import dev.lbuddyboy.commons.api.util.TimeDuration;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.api.MultiScope;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.command.impl.admin.GrantsCommand;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import dev.minechase.core.bukkit.util.NameMCUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * @author LBuddyBoy (dev.lbuddyboy)
 * @project LBuddyBoy Development
 * @file dev.lbuddyboy.arrow.command.essential
 * @since 4/15/2024
 */
public class NameMCCommand extends BaseCommand {

    @CommandAlias("namemc|freerank|claimrank|voterank")
    public void namemc(Player sender) {
        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());
        boolean cachedLike = user.getPersistentMetadata().getBoolean("nameMCLiked");

        if (cachedLike) {
            sender.sendMessage(CC.blend("[Free Rank] You have already claimed your free rank.", "&c", "&7"));
            return;
        }

        boolean liked = NameMCUtil.hasLiked(sender.getUniqueId());
        int votes = user.getPersistentMetadata().getInteger(User.TOTAL_VOTES_KEY);

        if (liked && votes > 0) {
            Rank rank = CorePlugin.getInstance().getRankHandler().getRank("member");

            if (rank == null) {
                sender.sendMessage(CC.blend("[Free Rank] There was an error processing the free rank. Try again later.", "&c", "&7"));
                return;
            }

            GrantsCommand.ogrant(Bukkit.getConsoleSender(), new AsyncCorePlayer(sender.getName()), rank, new TimeDuration("perm"), new MultiScope("GLOBAL"), "Like on NameMC");
            user.getPersistentMetadata().setBoolean("nameMCLiked", true);
            user.save();
            return;
        }

        sender.sendMessage(CC.translate(" "));
        sender.sendMessage(CC.translate(CC.blend("Free Rank Guide", "&2", "&a", true)));
        sender.sendMessage(CC.translate(" &7→ " + (liked ? "&m" : "") + "&fStep #1: &aLike https://namemc.com/server/play.steelpvp.com on NameMC!"));
        sender.sendMessage(CC.translate(" &7→ " + (votes > 0 ? "&m" : "") + "&fStep #2: &eRun &a/vote&e and vote on the lines."));
        sender.sendMessage(CC.translate(" &7→ &fStep #3: &eAfter doing all of those, run this command again."));
        sender.sendMessage(CC.translate(" "));
        sender.sendMessage(CC.translate(" &7After doing all of those you should be granted a Member rank."));
        sender.sendMessage(CC.translate(" &7If not please contact an staff member for assistance."));
        sender.sendMessage(CC.translate(" "));
    }

    @CommandAlias("resetnamemc")
    @CommandPermission("core.command.resetnamemc")
    @CommandCompletion("@players")
    public void resetnamemc(CommandSender sender, @Name("target") AsyncCorePlayer player) {
        player.getUser().whenCompleteExcept(user -> {
            user.getPersistentMetadata().setBoolean("nameMCLiked", false);
            BackendCommandUtil.announceWhenSaved(sender, user.saveNow(), "reset", user.getName() + "'s namemc reward status", "Free Rank Error", null,
                    () -> sender.sendMessage(CC.translate("&aSuccessfully reset " + user.getName() + "'s namemc reward status.")));
        }, (throwable -> sender.sendMessage(CC.translate("<blend:&4;&c>No player with the name '" + player.getName() + "' exists.</>"))));
    }

}
