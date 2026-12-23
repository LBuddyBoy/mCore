package dev.minechase.core.api.sync.model;

import java.util.UUID;

/**
 * A player's account on another service: their Discord or website account.
 */
public interface SyncLink {

    UUID getPlayerUUID();

    /**
     * @return the account's id on the other service
     */
    String getAccountId();

}
