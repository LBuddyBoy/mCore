package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.menu.season.vault.SeasonVaultAdminMenu;
import dev.minechase.core.bukkit.menu.season.vault.SeasonVaultMainMenu;
import org.bukkit.entity.Player;

@CommandAlias("seasonvault|sv")
public class SeasonVaultCommand extends BaseCommand {

    @Default
    public void def(Player sender) {
        new SeasonVaultMainMenu(sender.getUniqueId()).openMenu(sender);
    }

    @Subcommand("viewall")
    @CommandPermission("core.command.seasonvault.viewall")
    public void viewAll(Player sender) {
        sender.sendMessage(CC.translate("&aLoading all season vaults..."));

        CorePlugin.getInstance().getSeasonVaultHandler().getAll().whenCompleteAsync((seasonVaults, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                sender.sendMessage(CC.translate("&cAn error occurred while loading season vaults."));
                return;
            }

            new SeasonVaultAdminMenu(seasonVaults).openMenu(sender);
        });
    }
}
