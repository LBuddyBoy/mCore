package dev.minechase.core.bukkit.command.impl;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.menu.season.vault.SeasonVaultAdminMenu;
import dev.minechase.core.bukkit.menu.season.wrapped.SeasonWrappedMainMenu;
import org.bukkit.entity.Player;

@CommandAlias("seasonwrapped|swrapped|sw")
public class SeasonWrappedCommand extends BaseCommand {

    @Default
    public void def(Player sender) {
        CorePlugin.getInstance().getSeasonWrappedHandler().get(sender.getUniqueId()).whenCompleteAsync((seasonWrapped, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                sender.sendMessage(CC.translate("&cAn error occurred while loading your season wrapped data."));
                return;
            }

            new SeasonWrappedMainMenu(seasonWrapped).openMenu(sender);
        });
    }

}
