package dev.minechase.core.client;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * Turns a failed backend call into a short message a player can read.
 * Log the original exception separately; these messages leave out hosts, ports and stack traces.
 */
public final class BackendErrors {

    private BackendErrors() {
    }

    public static String describe(Throwable throwable) {
        Throwable cause = unwrap(throwable);

        if (cause instanceof BackendException backend) {
            return switch (backend.getStatus()) {
                case 401, 403 -> "This server isn't allowed to use the backend. Check backend.api-key in config.yml.";
                case 404 -> "The backend couldn't find it. It may have been deleted already.";
                case 409 -> backend.getReason() != null ? backend.getReason() : "That conflicts with existing data.";
                case 400 -> "The backend rejected the change" + (backend.getReason() != null ? ": " + backend.getReason() : ".");
                case 503 -> "The backend is still starting up. Try again in a moment.";
                default -> "The backend ran into an error. Check the backend console.";
            };
        }

        if (cause instanceof InterruptedIOException || cause instanceof TimeoutException) {
            return "The backend took too long to respond. Try again in a moment.";
        }

        if (cause instanceof ConnectException || cause instanceof UnknownHostException || cause instanceof IOException) {
            return "The backend is unreachable right now. Try again in a moment.";
        }

        return "Something went wrong. Check the server console for details.";
    }

    /**
     * @return true for failures that need no stack trace: the backend answered with an error, or couldn't be reached
     */
    public static boolean isExpected(Throwable throwable) {
        Throwable cause = unwrap(throwable);

        return cause instanceof BackendException || cause instanceof IOException || cause instanceof TimeoutException;
    }

    /**
     * @return the exception that actually failed, without CompletableFuture's wrappers
     */
    public static Throwable unwrap(Throwable throwable) {
        Throwable cause = throwable;

        while ((cause instanceof CompletionException || cause instanceof ExecutionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }

        return cause;
    }

    /**
     * Pulls "message" out of a Spring error body ({"status": 409, "message": "..."}), or returns null.
     */
    static String readReason(String body) {
        if (body == null || body.isBlank()) return null;

        try {
            var json = JsonParser.parseString(body).getAsJsonObject();
            if (json.has("message") && !json.get("message").isJsonNull()) {
                String message = json.get("message").getAsString();
                return message.isBlank() ? null : message;
            }
        } catch (Exception ignored) {
        }

        return null;
    }

}
