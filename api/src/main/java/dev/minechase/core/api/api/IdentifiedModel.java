package dev.minechase.core.api.api;

import java.util.UUID;

/**
 * A model that is saved and looked up by its id.
 */
public interface IdentifiedModel {

    UUID getId();

}
