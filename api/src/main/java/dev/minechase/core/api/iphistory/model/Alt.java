package dev.minechase.core.api.iphistory.model;

import java.util.UUID;

/**
 * Another player who last joined from the same IP.
 */
public record Alt(UUID uniqueId, String name) {

}
