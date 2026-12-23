package dev.minechase.core.bukkit.command.impl.staff;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.lbuddyboy.commons.component.FancyBuilder;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.iphistory.model.Alt;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.util.Symbols;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import org.apache.commons.lang3.text.WordUtils;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@CommandAlias("alts")
@CommandPermission("core.command.alts")
public class AltsCommand extends BaseCommand {

    @Default
    @CommandCompletion("@players")
    public void def(CommandSender sender, @Name("player") AsyncCorePlayer player) {
        player.getUser().whenCompleteAsyncExcept(user -> {
            sender.sendMessage(CC.translate("&aLoading " + player.getName() + "'s alts, this may take a few seconds..."));

            CorePlugin.getInstance().getIpHistoryHandler().fetchAlts(user.getUniqueId(), user.getCurrentIpAddress()).thenCompose(alts -> {
                // Wait for every alt's punishments, so none is missing from the message.
                List<CompletableFuture<List<Punishment>>> punishments = alts.stream()
                        .map(alt -> CorePlugin.getInstance().getPunishmentHandler().getActivePunishments(alt.uniqueId())).toList();

                return CompletableFuture.allOf(punishments.toArray(CompletableFuture[]::new)).thenAccept(ignored ->
                        this.send(sender, alts, punishments.stream().map(CompletableFuture::join).toList()));
            }).exceptionally(throwable -> {
                BackendCommandUtil.reportFailure(sender, "load", player.getName() + "'s alts", "Alts Error", throwable);
                return null;
            });
        }, (throwable -> sender.sendMessage(CoreConstants.INVALID_NAME(player))));
    }

    /**
     * @param punishments the active punishments of each alt, in the same order
     */
    private void send(CommandSender sender, List<Alt> alts, List<List<Punishment>> punishments) {
        FancyBuilder headerBuilder = new FancyBuilder("");
        FancyBuilder altsBuilder = new FancyBuilder("");

        for (PunishmentType type : PunishmentType.values()) {
            headerBuilder.append(getLabel(type))
                    .hover("&7Player is actively " + type.getPlural() + ".")
                    .append(" ");
        }

        if (alts.isEmpty()) altsBuilder.append("&cNone");

        for (int index = 0; index < alts.size(); index++) {
            Alt alt = alts.get(index);
            String name = "&7" + alt.name();
            List<String> info = new ArrayList<>();

            for (Punishment punishment : punishments.get(index).stream().sorted(Comparator.comparingInt(punishment -> punishment.getType().ordinal())).toList()) {
                PunishmentType type = punishment.getType();

                if (type == PunishmentType.WARN || type == PunishmentType.KICK) continue;

                name = CC.blend(alt.name(), type.getPrimaryColor(), type.getSecondaryColor());
                info.add(getLabel(type) + "&7: &aYes &7");
                info.add("&7" + Symbols.ARROWS_RIGHT + " &fDuration&7: &e" + punishment.getDurationString());
                info.add(" ");
            }

            if (info.isEmpty()) info.add("&7No additional info...");

            altsBuilder.append(name).hover(info).append(index + 1 < alts.size() ? "&7, " : "");
        }

        sender.sendMessage(" ");
        headerBuilder.send(sender);
        altsBuilder.send(sender);
        sender.sendMessage(" ");
    }

    private static String getLabel(PunishmentType type) {
        return CC.blend(WordUtils.capitalize(type.getPlural()), type.getPrimaryColor(), type.getSecondaryColor());
    }

}
