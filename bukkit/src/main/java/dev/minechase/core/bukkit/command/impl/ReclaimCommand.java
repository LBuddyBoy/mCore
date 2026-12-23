package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.model.UserMetadata;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import dev.minechase.core.bukkit.reclaim.Reclaim;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;

@CommandAlias("reclaim")
public class ReclaimCommand extends BaseCommand {

    @Default
    public void reclaim(Player sender) {
        User user = CorePlugin.getInstance().getUserHandler().getUser(sender.getUniqueId());
        UserMetadata metadata = user.getPersistentMetadata();
        Rank rank = user.getRank();

        if (CorePlugin.getInstance().getServerHandler().getLocalServer().isHub()) {
            sender.sendMessage(CC.blend("[Reclaim Error] There's no reclaims in the hub server.", "&c", "&7"));
            return;
        }

        if (rank == null) {
            sender.sendMessage(CC.blend("[Reclaim Error] There was an issue processing your rank. Contact an admin.", "&c", "&7"));
            return;
        }

        Reclaim reclaim = CorePlugin.getInstance().getReclaimHandler().getReclaims().get(rank);

        if (reclaim == null) {
            sender.sendMessage(CC.blend("[Reclaim Error] There's not reclaim for your rank.", "&c", "&7"));
            return;
        }

        if (metadata.getOrDefault(CorePlugin.getInstance().getServerName() + "-reclaimed", "").equals(rank.getId().toString())) {
            sender.sendMessage(CC.blend("[Reclaim Error] You have already reclaimed your rank.", "&c", "&7"));
            return;
        }

        for (String command : reclaim.getCommands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replaceAll("%player%", sender.getName()));
        }

        metadata.setUUID(CorePlugin.getInstance().getServerName() + "-reclaimed", rank.getId());
        user.save();
    }

    @Subcommand("reset")
    @CommandPermission("core.command.reclaim")
    @CommandCompletion("@players")
    public void reset(CommandSender sender, @Name("player") AsyncCorePlayer player) {
        player.getUUID().whenCompleteExcept(playerUUID -> {
            CorePlugin.getInstance().getUserHandler().getOrCreateAsync(playerUUID).thenCompose(user -> {
                user.getPersistentMetadata().remove(CorePlugin.getInstance().getServerName() + "-reclaimed");

                return user.saveNow();
            }).whenComplete((ignored, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(sender, "reset", player.getName() + "'s reclaim", "Reclaim Error", throwable);
                    return;
                }

                sender.sendMessage(CC.blend("[Reclaim Handler] Successfully reset " + UUIDUtils.getName(playerUUID) + "'s reclaim!", "&a", "&7"));
            });
        }, (throwable -> sender.sendMessage(CC.translate("<blend:&4;&c>No player with the name '" + player.getName() + "' exists.</>"))));
    }

    @Subcommand("resetall")
    @CommandPermission("core.command.reclaim")
    @CommandCompletion("@players")
    public void resetall(CommandSender sender) {
        Tasks.runAsync(() -> {
            for (String name : UUIDCache.getUuidToNames().values()) {
                reset(sender, new AsyncCorePlayer(name));
            }
        });
    }

    @Subcommand("create")
    @CommandPermission("core.command.reclaim")
    @CommandCompletion("@rank")
    public void create(Player sender, @Name("rank") Rank rank) {
        if (CorePlugin.getInstance().getReclaimHandler().getReclaims().containsKey(rank)) {
            sender.sendMessage(CC.blend("[Reclaim Error] There's already a reclaim for that rank created.", "&c", "&7"));
            return;
        }

        Reclaim reclaim = new Reclaim(rank.getName(), rank.getId(), Collections.singletonList("broadcast %player% has just reclaimed their " + rank.getName() + "Rank!"));

        CorePlugin.getInstance().getReclaimHandler().getReclaims().put(rank, reclaim);

        reclaim.save();

        sender.sendMessage(CC.blend("[Reclaim Handler] Successfully created a new reclaim for the " + rank.getName() + " reclaim!", "&a", "&7"));
    }

    @Subcommand("delete")
    @CommandPermission("core.command.reclaim")
    @CommandCompletion("@rank")
    public void delete(Player sender, @Name("rank") Rank rank) {
        if (!CorePlugin.getInstance().getReclaimHandler().getReclaims().containsKey(rank)) {
            sender.sendMessage(CC.blend("[Reclaim Error] There's not a reclaim for that rank.", "&c", "&7"));
            return;
        }

        Reclaim reclaim = CorePlugin.getInstance().getReclaimHandler().getReclaims().get(rank);
        CorePlugin.getInstance().getReclaimHandler().getReclaims().remove(rank);
        reclaim.delete();

        sender.sendMessage(CC.blend("[Reclaim Handler] Successfully deleted the reclaim for the " + rank.getName() + " reclaim!", "&a", "&7"));
    }

    @Subcommand("reload")
    @CommandPermission("core.command.reclaim")
    public void reload(CommandSender sender) {
        CorePlugin.getInstance().getReclaimHandler().reload();
        sender.sendMessage(CC.blend("[Reclaim Handler] Reloaded the reclaim config!", "&a", "&7"));
    }

}
