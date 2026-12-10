package dev.minechase.core.bukkit.api.event;

import dev.minechase.core.bukkit.hologram.model.IHologram;
import dev.minechase.core.bukkit.npc.model.INPC;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

@Getter
@Setter
public class PlayerAttackNPCEvent extends Event {

    private static final HandlerList HANDLERS_LIST = new HandlerList();

    private boolean cancelled;
    private final Player player;
    private final INPC npc;

    public PlayerAttackNPCEvent(Player player, INPC npc) {
        super(true);
        this.player = player;
        this.npc = npc;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS_LIST;
    }

}
