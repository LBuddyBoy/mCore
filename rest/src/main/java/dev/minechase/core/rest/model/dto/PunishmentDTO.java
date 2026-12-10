package dev.minechase.core.rest.model.dto;

import dev.minechase.core.api.api.IExpirable;
import dev.minechase.core.api.api.IRemovable;
import dev.minechase.core.api.api.ISendable;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import lombok.Data;

import java.util.UUID;

@Data
public class PunishmentDTO  implements IRemovable, ISendable, IExpirable {

    private final UUID id, senderUUID, targetUUID;
    private final PunishmentType type;
    private final long sentAt, duration;
    private final String reason, server;
    private final boolean ipRelated;

    private UUID removedBy = null;
    private String removedReason = null;
    private String removedOn = null;
    private long removedAt = Long.MAX_VALUE;
    private boolean removedSilent = false;

    public PunishmentDTO(Punishment punishment) {
        this.id = punishment.getId();
        this.senderUUID = punishment.getSenderUUID();
        this.targetUUID = punishment.getTargetUUID();
        this.type = punishment.getType();
        this.sentAt = punishment.getSentAt();
        this.duration = punishment.getDuration();
        this.reason = punishment.getReason();
        this.server = punishment.getServer();
        this.ipRelated = punishment.isIpRelated();
    }

    @Override
    public String getSenderName() {
        return ISendable.super.getSenderName().replaceAll("&4&l", "");
    }
}
