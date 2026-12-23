package dev.minechase.core.jda.command.impl;

import dev.minechase.core.api.sync.DiscordSyncHandler;
import dev.minechase.core.api.sync.model.SyncInformation;
import dev.minechase.core.api.sync.packet.discord.UserDiscordSyncPacket;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.packet.PlayerMessagePacket;
import dev.minechase.core.jda.CoreBot;
import dev.minechase.core.jda.command.Command;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

public class SyncCommand extends Command {

    public SyncCommand() {
        super("sync",
                Collections.emptyList(),
                Collections.singletonList(
                        new OptionData(OptionType.INTEGER, "code", "Code provided ingame to sync.", true, false)
                ),
                DefaultMemberPermissions.enabledFor(Permission.VIEW_CHANNEL), "Syncs your discord to your minecraft account", " <code>");
    }

    @Override
    public void send(SlashCommandInteractionEvent event) {
        if (event.getName().equals("sync")) {
            String userId = event.getUser().getId();
            OptionMapping mentioned = event.getInteraction().getOption("code");

            event.deferReply(true).queue();

            if (mentioned == null) {
                event.getHook().sendMessage("Code error.").setEphemeral(true).queue();
                return;
            }

            CoreBot.getInstance().getDiscordSyncHandler().getSyncInformation(userId).whenCompleteAsync((information, throwable) -> {
                if (throwable != null) {
                    throwable.printStackTrace();
                    event.getHook().sendMessage("Code error.").setEphemeral(true).queue();
                    return;
                }

                if (information != null) {
                    event.getHook().sendMessage("You are already synced to " + UUIDUtils.getName(information.getPlayerUUID()) + ".").setEphemeral(true).queue();
                    return;
                }

                this.redeem(event, mentioned.getAsInt());
            });
        }
    }

    private void redeem(SlashCommandInteractionEvent event, int code) {
        DiscordSyncHandler syncHandler = CoreBot.getInstance().getDiscordSyncHandler();

        syncHandler.getSyncCode(code).thenCompose(syncCode -> {
            if (syncCode == null) return CompletableFuture.completedFuture(null);

            SyncInformation information = new SyncInformation(syncCode.getPlayerUUID(), event.getUser().getId());

            return syncHandler.redeemCode(syncCode, information).thenApply(redeemed -> redeemed ? information : null);
        }).whenCompleteAsync((information, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                event.getHook().sendMessage("Couldn't sync your account. Use /sync discord ingame to check your code, then try again.").setEphemeral(true).queue();
                return;
            }

            if (information == null) {
                event.getHook().sendMessage("Code error couldn't find a code.").setEphemeral(true).queue();
                return;
            }

            event.getHook().sendMessage("You are now synced to " + UUIDUtils.getName(information.getPlayerUUID()) + ".").setEphemeral(true).queue();

            new UserDiscordSyncPacket(information).send();
            new PlayerMessagePacket(Arrays.asList(
                    "&aYour account is now synced with " + event.getUser().getEffectiveName()
            ), information.getPlayerUUID()).send();
        });
    }

}
