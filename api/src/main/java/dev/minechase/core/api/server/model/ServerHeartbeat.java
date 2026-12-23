package dev.minechase.core.api.server.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

/**
 * The part of a server that changes all the time. Every server sends its own to the others every few seconds or faster,
 * and keeps the newest on Redis for servers that start later. It is never saved to the database.
 */
@AllArgsConstructor
@Getter
public class ServerHeartbeat {

    private final String serverName;
    private final long sentAt, startedAt, stoppedAt;
    private final int playerCount;
    private final List<UUID> players;
    private final boolean chatMuted;
    private final long slowChatDelay;

}
