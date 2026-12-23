package dev.minechase.core.jda.command.impl;

import dev.minechase.core.api.sync.model.SyncInformation;
import dev.minechase.core.bukkit.packet.PlayerMessagePacket;
import dev.minechase.core.jda.CoreBot;
import dev.minechase.core.jda.command.Command;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

import java.util.Arrays;
import java.util.Collections;

public class SyncResetCommand extends Command {

    public SyncResetCommand() {
        super("syncreset",
                Collections.emptyList(),
                Collections.singletonList(
                        new OptionData(OptionType.USER, "user", "User that is synced.", true, false)
                ),
                DefaultMemberPermissions.enabledFor(Permission.VIEW_CHANNEL), "Resets your sync information.", " <user>");
    }

    @Override
    public void send(SlashCommandInteractionEvent event) {
        if (event.getName().equals("syncreset")) {
            OptionMapping mentioned = event.getInteraction().getOption("user");

            event.deferReply(true).queue();

            if (mentioned == null) {
                event.getHook().sendMessage("Please provide a user.").setEphemeral(true).queue();
                return;
            }

            User user = mentioned.getAsUser();

            CoreBot.getInstance().getDiscordSyncHandler().getSyncInformation(user.getId()).whenCompleteAsync((information, throwable) -> {
                if (throwable != null) {
                    throwable.printStackTrace();
                    event.getHook().sendMessage("Couldn't check if that user is synced. Try again later.").setEphemeral(true).queue();
                    return;
                }

                if (information == null) {
                    event.getHook().sendMessage("That user is not synced.").setEphemeral(true).queue();
                    return;
                }

                this.reset(event, user, information);
            });
        }
    }

    private void reset(SlashCommandInteractionEvent event, User user, SyncInformation information) {
        CoreBot.getInstance().getDiscordSyncHandler().pushUnlink(information).whenCompleteAsync((ignored, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                event.getHook().sendMessage("Couldn't reset " + user.getAsMention() + "'s sync information. Try again later.").setEphemeral(true).queue();
                return;
            }

            event.getHook().sendMessage("You reset " + user.getAsMention() + "'s sync information.").setEphemeral(true).queue();

            CoreBot.getInstance().getUserHandler().getOrCreateAsync(information.getPlayerUUID()).whenCompleteAsync((coreUser, throwable1) -> {
                if (throwable1 != null) {
                    throwable1.printStackTrace();
                    return;
                }

                CoreBot.getInstance().getGrantHandler().removeRole(coreUser, coreUser.getActiveGrant(), information);
            });

            new PlayerMessagePacket(Arrays.asList(
                    "&cYour account is no longer synced with " + user.getEffectiveName()
            ), information.getPlayerUUID()).send();
        });
    }

}
