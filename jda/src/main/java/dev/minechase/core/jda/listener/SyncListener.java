package dev.minechase.core.jda.listener;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.sync.model.GlobalChatMessage;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.packet.GlobalChatMessagePacket;
import dev.minechase.core.jda.CoreBot;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;

public class SyncListener extends ListenerAdapter {

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        super.onMessageReceived(event);

        if (event.getAuthor().isBot()) return;

        String channelId = event.getChannel().getId();
        Member member = event.getMember();
        Message message = event.getMessage();

        if (!channelId.equals(CoreBot.getInstance().getConfig().getString("discord.sync-channel-id"))) return;
        if (member == null) return;
        if (message.isWebhookMessage()) return;

        CoreAPI.getInstance().getDiscordSyncHandler().getSyncInformation(member.getId()).whenCompleteAsync((information, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                return;
            }

            if (information == null) {
                message.delete().queue();
                return;
            }

            String playerName = UUIDUtils.getName(information.getPlayerUUID());
            GlobalChatMessage chatMessage = new GlobalChatMessage(
                    information.getPlayerUUID(),
                    playerName,
                    "",
                    message.getContentRaw(),
                    System.currentTimeMillis()
            );

            new GlobalChatMessagePacket(chatMessage, channelId, true).send();
        });
    }
}
