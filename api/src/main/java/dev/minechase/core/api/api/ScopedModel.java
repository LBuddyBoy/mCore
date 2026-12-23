package dev.minechase.core.api.api;

import java.util.UUID;

/**
 * A model with an id, a name and scopes, e.g. a rank or a tag.
 */
public interface ScopedModel extends IScoped {

    UUID getId();

    String getName();

}
