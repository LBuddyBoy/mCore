package dev.minechase.core.client;

import dev.minechase.core.api.backend.TemporaryFailure;
import lombok.Getter;
import retrofit2.Response;

/**
 * The backend answered, but not with a 2xx status.
 */
@Getter
public class BackendException extends RuntimeException implements TemporaryFailure {

    private final int status;
    /**
     * The backend's own explanation ("message" in its error body), or null.
     */
    private final String reason;

    public BackendException(int status, String body) {
        super("Backend API returned " + status + (body == null || body.isBlank() ? "" : ": " + body));
        this.status = status;
        this.reason = BackendErrors.readReason(body);
    }

    /**
     * @return true for 502, 503 and 504, which the backend (or a proxy in front of it) sends while it is starting
     */
    @Override
    public boolean isTemporary() {
        return this.status >= 502 && this.status <= 504;
    }

    /**
     * @return the response body, or throws if the status was not 2xx
     */
    public static String check(Response<String> response) {
        if (response.isSuccessful()) return response.body();

        String error = null;

        try (var body = response.errorBody()) {
            if (body != null) error = body.string();
        } catch (Exception ignored) {
        }

        throw new BackendException(response.code(), error);
    }

}
