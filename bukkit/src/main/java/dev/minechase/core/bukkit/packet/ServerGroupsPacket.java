package dev.minechase.core.bukkit.packet;

import dev.lbuddyboy.commons.api.redis.packet.Packet;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.server.ServerGroups;
import dev.minechase.core.api.user.model.User;
import dev.minechase.core.bukkit.CorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Changes the groups of one server from any other server, and saves them in that server's config.yml.
 */
public class ServerGroupsPacket implements Packet {

    private final String serverName;
    private final List<String> groups;

    public ServerGroupsPacket(String serverName, List<String> groups) {
        this.serverName = serverName;
        this.groups = ServerGroups.normalize(groups);
    }

    @Override
    public void receive() {
        CorePlugin plugin = CorePlugin.getInstance();

        if (!plugin.getServerName().equalsIgnoreCase(this.serverName)) return;

        Tasks.run(() -> {
            plugin.getConfig().set("serverGroups", this.groups);
            plugin.saveConfig();
            plugin.updateLocalServer();

            // Other ranks and permissions may apply here now.
            for (Player player : Bukkit.getOnlinePlayers()) {
                User user = plugin.getUserHandler().getUser(player.getUniqueId());

                if (user == null) continue;

                user.updateActiveGrant().thenRun(() -> plugin.getPermissionHandler().updatePermissions(player.getUniqueId()));
            }
        });
    }

}
