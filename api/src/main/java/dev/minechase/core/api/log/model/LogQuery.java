package dev.minechase.core.api.log.model;

import lombok.Builder;
import lombok.With;

import java.util.UUID;

/**
 * Which logs to load. Everything except the limit is optional; null means "any".
 * Logs come newest first, one batch at a time.
 *
 * @param target   only logs about this player
 * @param sender   only logs of something this player did
 * @param server   only logs from this server; logs that don't belong to a server are always included
 * @param type     only logs of this type
 * @param before   only logs older than this time, or as old but sorted after {@code beforeId}
 * @param beforeId the id of the last log already loaded; set together with {@code before}
 * @param limit    the most logs to return
 */
@Builder
@With
public record LogQuery(UUID target, UUID sender, String server, CoreLogType type, Long before, UUID beforeId, int limit) {

    public static final int DEFAULT_LIMIT = 200, MAX_LIMIT = 500;

    public LogQuery {
        limit = limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
    }

    /**
     * @return the same query, for the batch that follows the given log
     */
    public LogQuery after(CoreLog last) {
        return this.withBefore(last.getLoggedAt()).withBeforeId(last.getId());
    }

    /**
     * Checks everything that Mongo can't, because the players and server are stored inside JSON text.
     */
    public boolean matches(CoreLog log) {
        if (this.target != null && !(log instanceof TargetLog targetLog && this.target.equals(targetLog.getTargetUUID()))) return false;
        if (this.sender != null && !(log instanceof SenderLog senderLog && this.sender.equals(senderLog.getSenderUUID()))) return false;

        return this.server == null || !(log instanceof ScopedLog scopedLog) || this.server.equalsIgnoreCase(scopedLog.getSentOn());
    }

}
