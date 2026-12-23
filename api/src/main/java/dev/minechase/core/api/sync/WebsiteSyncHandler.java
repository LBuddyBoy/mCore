package dev.minechase.core.api.sync;

import com.google.gson.JsonArray;
import dev.lbuddyboy.commons.api.APIConstants;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.sync.model.GlobalChatMessage;
import dev.minechase.core.api.sync.model.WebsiteSyncInformation;
import dev.minechase.core.api.sync.packet.website.WebsiteSyncInformationRemovePacket;
import dev.minechase.core.api.sync.packet.website.WebsiteSyncInformationUpdatePacket;
import dev.minechase.core.api.sync.store.MongoSyncStore;
import dev.minechase.core.api.sync.store.SyncStore;

import java.util.UUID;

public class WebsiteSyncHandler extends SyncHandler<WebsiteSyncInformation> {

    public WebsiteSyncHandler() {
        this(new MongoSyncStore<>("WebsiteSyncInformation", "WebsiteSyncCodes", "websiteUserId", WebsiteSyncInformation::new,
                WebsiteSyncInformationUpdatePacket::new, WebsiteSyncInformationRemovePacket::new));
    }

    public WebsiteSyncHandler(SyncStore<WebsiteSyncInformation> store) {
        super(store, WebsiteSyncInformation::new);
    }

    public void postChatMessage(UUID playerUUID, String playerName, String serverName, String chatMessage) {
        CoreAPI.getInstance().getRedisHandler().executeCommand(redis -> {
            GlobalChatMessage message = new GlobalChatMessage(
                    playerUUID,
                    playerName,
                    serverName,
                    chatMessage,
                    System.currentTimeMillis()
            );
            JsonArray messages = new JsonArray();

            if (redis.hexists("mCoreMessages", serverName)) {
                String messagesString = redis.hget("mCoreMessages", serverName);
                messages = APIConstants.PARSER.parse(messagesString).getAsJsonArray();
            }

            messages.add(message.toJSON());
            redis.hset("mCoreMessages", serverName, messages.toString());

            return null;
        });
    }

}
