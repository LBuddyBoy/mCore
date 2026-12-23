package dev.minechase.core.api.backend;

/**
 * Implemented by backend errors that may go away on their own, e.g. while the backend is still starting.
 */
public interface TemporaryFailure {

    boolean isTemporary();

}
