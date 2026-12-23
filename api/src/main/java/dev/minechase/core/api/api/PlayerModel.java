package dev.minechase.core.api.api;

import java.util.UUID;

/**
 * Something given to one player that can run out or be removed, e.g. a grant. Once removed, it stays removed.
 */
public interface PlayerModel extends ISendable, IExpirable, IRemovable {

    UUID getId();

    void remove(UUID removedBy, String removedReason);

}
