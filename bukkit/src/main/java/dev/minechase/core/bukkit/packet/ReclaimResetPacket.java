package dev.minechase.core.bukkit.packet;

import dev.minechase.core.api.packet.ServerResponsePacket;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.api.user.model.UserMetadata;
import dev.minechase.core.api.util.UUIDUtils;
import dev.minechase.core.bukkit.CorePlugin;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.UUID;

@Getter
public class ReclaimResetPacket extends ServerResponsePacket {

    private final UUID targetUUID;
    private final String resetServer;
    private final String executeServer;

    public ReclaimResetPacket(UUID targetUUID, String resetServer) {
        this.targetUUID = targetUUID;
        this.resetServer = resetServer;
        this.executeServer = CorePlugin.getInstance().getServerName();
    }

    @Override
    public void onReceiveExecuteServer() {
        CorePlugin.getInstance().getUserHandler().getOrCreateAsync(this.targetUUID).whenCompleteAsync(((user, throwable) -> {
            if (throwable != null) {
                throwable.printStackTrace();
                return;
            }

            UserMetadata metadata = user.getPersistentMetadata();

            metadata.remove(this.resetServer + "-reclaimed");
            user.save(true);
        }));
    }

    @Override
    public void onReceiveOtherServer() {
        User user = CorePlugin.getInstance().getUserHandler().getUser(this.targetUUID);

        if (user == null) return;

        UserMetadata metadata = user.getPersistentMetadata();

        metadata.remove(this.resetServer + "-reclaimed");
        user.save(true);
    }
}
