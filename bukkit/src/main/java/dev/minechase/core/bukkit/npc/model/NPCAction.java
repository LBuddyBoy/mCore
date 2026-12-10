package dev.minechase.core.bukkit.npc.model;

import dev.lbuddyboy.commons.util.CC;
import dev.minechase.core.velocity.packet.PlayerSendToServerPacket;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Something that happens when a player clicks an NPC.
 * Stored in npc configs as {@code CLICK;TYPE;value}.
 */
@Getter
@AllArgsConstructor
public class NPCAction {

    private ClickTrigger trigger;
    private ActionType type;
    private String value;

    public NPCAction copy() {
        return new NPCAction(this.trigger, this.type, this.value);
    }

    public boolean matches(boolean leftClick) {
        return this.trigger == ClickTrigger.ANY || (leftClick ? this.trigger == ClickTrigger.LEFT : this.trigger == ClickTrigger.RIGHT);
    }

    public void execute(Player player) {
        String value = this.value.replace("%player%", player.getName());

        switch (this.type) {
            case PLAYER_COMMAND -> player.performCommand(value.startsWith("/") ? value.substring(1) : value);
            case CONSOLE_COMMAND -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), value.startsWith("/") ? value.substring(1) : value);
            case MESSAGE -> player.sendMessage(CC.translate(value));
            case QUEUE -> player.performCommand("joinqueue " + value);
            case SEND -> new PlayerSendToServerPacket(player.getUniqueId(), value).send();
        }
    }

    public String serialize() {
        return this.trigger.name() + ";" + this.type.name() + ";" + this.value;
    }

    public static NPCAction deserialize(String input) {
        String[] parts = input.split(";", 3);

        if (parts.length < 3) return null;

        try {
            return new NPCAction(ClickTrigger.valueOf(parts[0]), ActionType.valueOf(parts[1]), parts[2]);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public void setTrigger(ClickTrigger trigger) {
        this.trigger = trigger;
    }

    public void setValue(String value) {
        this.value = value;
    }

    @Getter
    @AllArgsConstructor
    public enum ClickTrigger {
        RIGHT("Right Click"),
        LEFT("Left Click"),
        ANY("Any Click");

        private final String displayName;

        public ClickTrigger next() {
            return values()[(this.ordinal() + 1) % values().length];
        }
    }

    @Getter
    @AllArgsConstructor
    public enum ActionType {
        PLAYER_COMMAND("Player Command", Material.COMMAND_BLOCK, "&aType the command the player runs (without the /). Use %player% for their name."),
        CONSOLE_COMMAND("Console Command", Material.REPEATING_COMMAND_BLOCK, "&aType the command the console runs (without the /). Use %player% for their name."),
        MESSAGE("Message", Material.PAPER, "&aType the message to send. Color codes and %player% work."),
        QUEUE("Join Queue", Material.CLOCK, "&aType the server name to queue the player for."),
        SEND("Send To Server", Material.ENDER_EYE, "&aType the server name to send the player to (skips the queue).");

        private final String displayName;
        private final Material icon;
        private final String prompt;
    }

}
