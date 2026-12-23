package dev.minechase.core.bukkit.command.impl.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Name;
import co.aikar.commands.annotation.Subcommand;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.lbuddyboy.commons.api.util.TimeDuration;
import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.MultiScope;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import dev.minechase.core.api.rank.model.Rank;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.model.AsyncCorePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@CommandAlias("core|mcore")
public class CoreCommand extends BaseCommand {

    private static final UUID SENDER_UUID = null;
    private static final UUID TARGET_UUID = UUID.fromString("2732a2e3-2641-4888-81e7-de4282debeea");
    private static final String TARGET_IP = "testing_ip";

    @Subcommand("reload")
    @CommandPermission("core.owner")
    public void reload(CommandSender sender) {
        CorePlugin.getInstance().reloadConfig();
        CorePlugin.getInstance().getModules().forEach(IModule::reload);
        sender.sendMessage(CC.translate("&aReloaded mCore config.yml"));
    }

    @Subcommand("test punishments save")
    @CommandPermission("core.owner")
    public void testPunishmentsSave(CommandSender sender, @Name("amount") int amount) {
        long startedAt = System.currentTimeMillis();

        sender.sendMessage(CC.translate("&aExecuting punishments save test..."));

        CompletableFuture.runAsync(() -> {
            List<CompletableFuture<Void>> saves = new ArrayList<>();

            for (int i = 0; i < amount; i++) {
                Punishment punishment = new Punishment(
                        sender instanceof Player senderPlayer ? senderPlayer.getUniqueId() : null,
                        TARGET_UUID,
                        PunishmentType.values()[ThreadLocalRandom.current().nextInt(PunishmentType.values().length)],
                        new TimeDuration("15s").transform(),
                        "Punishments Testing",
                        CorePlugin.getInstance().getServerName(),
                        (sender instanceof Player player ? player.getAddress().getHostName() : null),
                        TARGET_IP,
                        false,
                        false,
                        false
                );

                saves.add(CorePlugin.getInstance().getPunishmentHandler().pushUpdate(punishment));
            }

            CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new)).whenComplete((ignored, throwable) -> {
                if (throwable != null) {
                    throwable.printStackTrace();
                    sender.sendMessage(CC.translate("&cSome punishments couldn't be saved. Check console for more info."));
                    return;
                }

                sender.sendMessage(CC.translate("&aFinished punishments save test in " + (System.currentTimeMillis() - startedAt) + " ms"));
            });
        }, CoreAPI.POOL);
    }

    @Subcommand("test punishments fetch")
    @CommandPermission("core.owner")
    public void testPunishmentsFetch(CommandSender sender) {
        long startedAt = System.currentTimeMillis();

        sender.sendMessage(CC.translate("&aExecuting punishments fetch test..."));

        CompletableFuture.runAsync(() -> {
            CorePlugin.getInstance().getPunishmentHandler().fetchAllActivePunishments(null).whenCompleteAsync((punishments, throwable) -> {
                if (throwable != null) {
                    throwable.printStackTrace();
                    return;
                }

                punishments.forEach(punishment -> System.out.println(punishment.getId()));

                sender.sendMessage(CC.translate("&aFinished punishments fetch test in " + (System.currentTimeMillis() - startedAt) + " ms"));
            });
        }, CoreAPI.POOL);
    }

    @Subcommand("test punishments fetchrelating")
    @CommandPermission("core.owner")
    public void testPunishmentsFetchRelating(CommandSender sender) {
        long startedAt = System.currentTimeMillis();

        sender.sendMessage(CC.translate("&aExecuting punishments fetch relating test..."));

        CompletableFuture.runAsync(() -> {
            CorePlugin.getInstance().getPunishmentHandler().getSnapshotsRelating(TARGET_UUID, TARGET_IP).whenCompleteAsync((punishments, throwable) -> {
                if (throwable != null) {
                    throwable.printStackTrace();
                    return;
                }

                punishments.forEach(punishment -> System.out.println(punishment.punishment().getId()));

                sender.sendMessage(CC.translate("&aFinished punishments fetch relating test in " + (System.currentTimeMillis() - startedAt) + " ms"));
            });
        }, CoreAPI.POOL);
    }

    @Subcommand("betatest")
    @CommandPermission("core.owner")
    public void betatest(CommandSender sender) {
        List<String> minecraftNames = Arrays.asList(
                "BThe",
                "evilsharp",
                "tuffboiiiinoah67",
                "ssleepiess",
                "miseriecantare",
                "Sichenze",
                "Fxqmee",
                "spookystevvn",
                "Schmiti_",
                "GUNS4DAYZ",
                "MommyTaker",
                "Windows10Laptop",
                "Aqualor",
                "doota",
                "resthree",
                "Rave35",
                "Bwnks",
                "RocketMaid",
                "krylolol",
                "Asynchronized",
                "_Darwish",
                "Arakrecruit67",
                "prodxgy",
                "x1shu",
                "Go1die",
                "OUTM",
                "Bluzy_YT",
                "NoVaIllusi0nZ",
                "MJXJ3x",
                "Ulf",
                "Swayse",
                "DevvyVR",
                "Zuuus",
                "huskss",
                "Splinian",
                "xicz",
                "Cr1tic4ls",
                "Alzxdnr",
                "RecallingMan",
                "moistp",
                "Disconnnected",
                "Golqn",
                "BigKami",
                "0Koro",
                "melonitena",
                "Glocktq",
                "Jagdas",
                "Arsle",
                "lilzeyy",
                "mrgoodasian",
                "ogcp",
                "affanasim19",
                "FreakyCosmos",
                "kadenthecanadian",
                "syndicatena",
                "nethergangster",
                "lorzons",
                "IGotKash",
                "xXclownpirecePVPskilz2001xX",
                "Itle",
                "LobsterLarry",
                "Error110",
                "FalseDamaged",
                "Jayden7566",
                "GoyGoyGoySahur",
                "MyWifiIsDogsh",
                "Sihor",
                "MelonIsNotAFruit",
                "SebbyV",
                "Kylaz",
                "Crating",
                "WilleebMC",
                "HAMBURGAAA",
                "Ily_Mildy",
                "Haxx0r",
                "Gllory",
                "Underones",
                "wxpz",
                "Cr1tted",
                "Amplifed",
                "comfluvscats",
                "iamhurt",
                "Washmybelleh",
                "7544",
                "Zufenic",
                "RiverrxD",
                "xViq",
                "LUCQAWEEN"
        );

        Rank rank = CorePlugin.getInstance().getRankHandler().getRank("betatester");

        for (String minecraftName : minecraftNames) {
            GrantsCommand.ogrant(sender, new AsyncCorePlayer(minecraftName), rank, new TimeDuration("7d"), new MultiScope("GLOBAL"), "Beta Test Script");
        }
    }

}
