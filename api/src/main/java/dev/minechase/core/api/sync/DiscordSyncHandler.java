package dev.minechase.core.api.sync;

import dev.minechase.core.api.sync.model.SyncInformation;
import dev.minechase.core.api.sync.packet.discord.DiscordSyncInformationRemovePacket;
import dev.minechase.core.api.sync.packet.discord.DiscordSyncInformationUpdatePacket;
import dev.minechase.core.api.sync.store.MongoSyncStore;
import dev.minechase.core.api.sync.store.SyncStore;

public class DiscordSyncHandler extends SyncHandler<SyncInformation> {

    public DiscordSyncHandler() {
        this(new MongoSyncStore<>("SyncInformation", "DiscordSyncCodes", "discordMemberId", SyncInformation::new,
                DiscordSyncInformationUpdatePacket::new, DiscordSyncInformationRemovePacket::new));
    }

    public DiscordSyncHandler(SyncStore<SyncInformation> store) {
        super(store, SyncInformation::new);
    }

}
