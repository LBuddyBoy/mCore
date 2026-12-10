package dev.minechase.core.bukkit.packet;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.sync.model.GlobalChatMessage;
import dev.minechase.core.jda.CoreBot;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;

@AllArgsConstructor
@Getter
public class GlobalChatMessagePacket extends ServerResponsePacket {

    private final GlobalChatMessage chatMessage;
    private final String discordChannelId;
    private final boolean playerMessage;
    private final String executeServer;

    public GlobalChatMessagePacket(GlobalChatMessage chatMessage, String discordChannelId, boolean playerMessage) {
        this.chatMessage = chatMessage;
        this.discordChannelId = discordChannelId;
        this.playerMessage = playerMessage;
        this.executeServer = CoreAPI.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {

    }

    @Override
    public void onReceiveOtherServer() {
        if (this.discordChannelId == null || this.discordChannelId.isBlank()) return;

        TextChannel channel = CoreBot.getInstance().getJda().getTextChannelById(this.discordChannelId);

        if (channel == null) {
            System.out.println("Couldn't find discord channel id: " + this.discordChannelId + " [" + this.executeServer + "]");
            return;
        }

        String message = this.chatMessage.getMessage();

        if (!this.playerMessage) {
            channel.sendMessage(message).queue();
            return;
        }

        CoreAPI.getInstance().getUserHandler().getOrCreateAsync(this.chatMessage.getPlayerUUID()).whenCompleteAsync((user, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                return;
            }

            String rankName = user.getRank().getDisplayName().replaceAll("(?i)[§&][0-9A-FK-OR]|[§&]x(?:[§&][0-9A-F]){6}|&#[0-9A-Fa-f]{6}", "");

            channel.sendMessage("**[" + rankName + "] " + user.getName() + ":** " + message).queue();
        });
    }

}
