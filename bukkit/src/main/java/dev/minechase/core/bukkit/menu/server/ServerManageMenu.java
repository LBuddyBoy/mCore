package dev.minechase.core.bukkit.menu.server;

import dev.lbuddyboy.commons.api.util.StringUtils;
import dev.lbuddyboy.commons.api.util.TimeDuration;
import dev.lbuddyboy.commons.menu.IButton;
import dev.lbuddyboy.commons.menu.IMenu;
import dev.lbuddyboy.commons.util.CC;
import dev.lbuddyboy.commons.util.ConversationBuilder;
import dev.lbuddyboy.commons.util.ItemFactory;
import dev.lbuddyboy.commons.util.Tasks;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.model.QueuePlayer;
import dev.minechase.core.api.util.CoreDuration;
import dev.minechase.core.bukkit.CoreConstants;
import dev.minechase.core.bukkit.CorePlugin;
import dev.minechase.core.bukkit.api.BukkitChatHandler;
import dev.minechase.core.bukkit.packet.ServerChatPacket;
import dev.minechase.core.bukkit.util.BackendCommandUtil;
import lombok.AllArgsConstructor;
import org.bukkit.Material;
import org.bukkit.conversations.Prompt;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Chat, queue and group controls for one Minecraft server. Works for any server, not just the one the player is on.
 */
@AllArgsConstructor
public class ServerManageMenu extends IMenu {

    private static final String MUTE_PERM = "core.command.mutechat";
    private static final String SLOW_PERM = "core.command.slowchat";
    private static final String QUEUE_PERM = "core.command.pausequeue";
    private static final int DEFAULT_SLOW_DELAY = 3;
    private static final int LISTED_QUEUE_PLAYERS = 10;

    private final String serverName;

    @Override
    public String getTitle(Player player) {
        return "Manage: " + this.serverName;
    }

    @Override
    public int getSize(Player player) {
        return 36;
    }

    // The server applies changes itself and reports back within a second, so keep refreshing.
    @Override
    public boolean autoUpdating(Player player) {
        return true;
    }

    @Override
    public Map<Integer, IButton> getButtons(Player player) {
        Map<Integer, IButton> buttons = new HashMap<>();
        CoreServer server = this.getServer();

        buttons.put(1, new BackButton(ServersMenu::new));

        if (server == null) return buttons;

        buttons.put(5, new InfoButton(server));
        if (player.hasPermission(MUTE_PERM)) buttons.put(20, new MuteButton(server));
        if (player.hasPermission(SLOW_PERM)) buttons.put(22, new SlowButton(server));
        if (player.hasPermission(QUEUE_PERM) && !server.isHub()) buttons.put(24, new QueueButton(server));
        if (player.hasPermission(CoreConstants.SERVER_GROUPS_PERM)) buttons.put(26, new GroupsButton(server));

        return buttons;
    }

    private CoreServer getServer() {
        return CorePlugin.getInstance().getServerHandler().getServer(this.serverName);
    }

    /**
     * Tells the player why if the server can't be changed right now.
     */
    static boolean canControl(Player player, CoreServer server, String permission) {
        if (!player.hasPermission(permission)) {
            player.sendMessage(CC.translate("<blend:&4;&c>You don't have permission to do that.</>"));
            return false;
        }

        if (server == null || !server.isOnline()) {
            player.sendMessage(CC.translate("<blend:&4;&c>That server is offline, so it can't be changed right now.</>"));
            return false;
        }

        return true;
    }

    private void prompt(Player player, String message, Consumer<String> onResponse) {
        player.closeInventory();
        player.beginConversation(new ConversationBuilder(player)
                .stringPrompt(message, (context, response) -> {
                    Tasks.run(() -> {
                        if (!response.equalsIgnoreCase("cancel")) onResponse.accept(response);

                        new ServerManageMenu(this.serverName).openMenu(player);
                    });
                    return Prompt.END_OF_CONVERSATION;
                })
                .echo(false)
                .build());
    }

    @AllArgsConstructor
    public static class InfoButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            return ServersMenu.createServerItem(this.server);
        }

    }

    @AllArgsConstructor
    public class MuteButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            boolean muted = this.server.isChatMuted();
            List<String> lore = new ArrayList<>(List.of(
                    "&fStatus&7: " + (muted ? "&cMuted" : "&aNot muted"),
                    "&7Only affects " + serverName + ".",
                    " "
            ));

            if (muted) {
                lore.add("&aClick to unmute.");
            } else {
                lore.add("&aLeft click to mute until you unmute it.");
                lore.add("&aRight click to mute for a set time.");
            }

            return new ItemFactory(muted ? Material.RED_DYE : Material.LIME_DYE)
                    .displayName("<blend:&6;&e>&lMute Chat</>")
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (!canControl(player, this.server, MUTE_PERM)) return;

            String senderName = BukkitChatHandler.getSenderName(player);

            if (this.server.isChatMuted()) {
                ServerChatPacket.unmute(serverName, senderName).send();
                return;
            }

            if (!clickType.isRightClick()) {
                ServerChatPacket.mute(serverName, senderName, new TimeDuration("perm").transform()).send();
                return;
            }

            prompt(player, "&aType how long to mute the chat, like 10m or 1h. Type 'cancel' to stop.", response -> {
                long duration = parseDuration(response);

                if (duration <= 0) {
                    player.sendMessage(CC.translate("&cInvalid duration... &7(You tried: " + response + ")"));
                    return;
                }

                ServerChatPacket.mute(serverName, senderName, duration).send();
            });
        }

        private long parseDuration(String input) {
            try {
                return new CoreDuration(input).transform();
            } catch (IllegalArgumentException e) {
                return -1L;
            }
        }

    }

    @AllArgsConstructor
    public class SlowButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            boolean slowed = this.server.isChatSlowed();
            List<String> lore = new ArrayList<>(List.of(
                    "&fStatus&7: " + (slowed ? "&e" + this.server.getSlowChatDelay() + " seconds between messages" : "&aNot slowed"),
                    "&7Only affects " + serverName + ".",
                    " "
            ));

            if (slowed) {
                lore.add("&aClick to turn off.");
            } else {
                lore.add("&aLeft click for a " + DEFAULT_SLOW_DELAY + " second delay.");
                lore.add("&aRight click to choose the delay.");
            }

            return new ItemFactory(Material.CLOCK)
                    .displayName("<blend:&6;&e>&lSlow Chat</>")
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (!canControl(player, this.server, SLOW_PERM)) return;

            String senderName = BukkitChatHandler.getSenderName(player);

            if (this.server.isChatSlowed()) {
                ServerChatPacket.unslow(serverName, senderName).send();
                return;
            }

            if (!clickType.isRightClick()) {
                this.slow(senderName, DEFAULT_SLOW_DELAY);
                return;
            }

            prompt(player, "&aType how many seconds players wait between messages. Type 'cancel' to stop.", response -> {
                int delay;

                try {
                    delay = Integer.parseInt(response.trim());
                } catch (NumberFormatException e) {
                    delay = 0;
                }

                if (delay <= 0) {
                    player.sendMessage(CC.translate("&cInvalid number of seconds... &7(You tried: " + response + ")"));
                    return;
                }

                this.slow(senderName, delay);
            });
        }

        private void slow(String senderName, int delay) {
            ServerChatPacket.slow(serverName, senderName, delay, new TimeDuration("perm").transform()).send();
        }

    }

    @AllArgsConstructor
    public class QueueButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            boolean paused = this.server.isQueuePaused();
            List<QueuePlayer> queued = this.server.getSortedQueuePlayers();
            List<String> lore = new ArrayList<>(List.of(
                    "&fStatus&7: " + (paused ? "&cPaused" : "&aRunning"),
                    "&fQueued&7: &e" + queued.size()
            ));

            queued.stream().limit(LISTED_QUEUE_PLAYERS).forEach(queuePlayer ->
                    lore.add("&7#" + queuePlayer.getPosition() + " &f" + queuePlayer.getPlayerName() + (queuePlayer.isOffline() ? " &c(offline)" : "")));
            if (queued.size() > LISTED_QUEUE_PLAYERS) lore.add("&7and " + (queued.size() - LISTED_QUEUE_PLAYERS) + " more");

            lore.add(" ");
            lore.add("&aLeft click to " + (paused ? "resume" : "pause") + " the queue.");
            if (!queued.isEmpty()) lore.add("&cShift right click to remove everyone from it.");

            return new ItemFactory(paused ? Material.RED_CONCRETE : Material.LIME_CONCRETE)
                    .displayName("<blend:&6;&e>&lQueue</>")
                    .lore(lore)
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (!canControl(player, this.server, QUEUE_PERM)) return;

            if (clickType == ClickType.SHIFT_RIGHT) {
                List<QueuePlayer> queued = this.server.getQueuePlayers();

                queued.forEach(queuePlayer -> CorePlugin.getInstance().getServerHandler().removeFromQueue(queuePlayer.getPlayerUUID()));
                player.sendMessage(CC.translate("<blend:&2;&a>Removed " + queued.size() + " players from " + serverName + "'s queue!</>"));
                return;
            }

            if (!clickType.isLeftClick()) return;

            boolean paused = !this.server.isQueuePaused();

            CorePlugin.getInstance().getServerHandler().pushQueuePaused(this.server, paused).whenComplete((ignored, throwable) -> {
                if (throwable != null) {
                    BackendCommandUtil.reportFailure(player, paused ? "pause" : "unpause", "that queue", "Queue Error", throwable);
                    return;
                }

                player.sendMessage(CC.translate(paused
                        ? "<blend:&3;&b>Successfully paused " + serverName + "'s queue!</>"
                        : "<blend:&2;&a>Successfully unpaused " + serverName + "'s queue!</>"));
            });
        }

    }

    @AllArgsConstructor
    public class GroupsButton extends IButton {

        private final CoreServer server;

        @Override
        public ItemStack getItem(Player player) {
            return new ItemFactory(Material.NAME_TAG)
                    .displayName("<blend:&6;&e>&lGroups</>")
                    .lore(
                            "&fGroups&7: &e" + StringUtils.join(this.server.getGroups(), ", "),
                            "&7Decide which ranks and permissions work here.",
                            " ",
                            "&aClick to edit."
                    )
                    .build();
        }

        @Override
        public void action(Player player, ClickType clickType, int slot) {
            if (!canControl(player, this.server, CoreConstants.SERVER_GROUPS_PERM)) return;

            new ServerGroupsMenu(serverName).openMenu(player);
        }

    }

}
