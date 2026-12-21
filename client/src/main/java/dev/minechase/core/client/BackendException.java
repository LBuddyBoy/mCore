package dev.minechase.core.client;

import lombok.Getter;
import retrofit2.Response;

/**
 * The backend answered, but not with a 2xx status.
 */
@Getter
public class BackendException extends RuntimeException {

    private final int status;

    public BackendException(int status, String message) {
        super("Backend API returned " + status + (message == null || message.isBlank() ? "" : ": " + message));
        this.status = status;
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
