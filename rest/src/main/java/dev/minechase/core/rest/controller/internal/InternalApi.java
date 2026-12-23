package dev.minechase.core.rest.controller.internal;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.ICoreAPI;
import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.StoreBacked;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.function.Function;

/**
 * Helpers shared by the /api/internal controllers.
 */
final class InternalApi {

    private InternalApi() {
    }

    static ICoreAPI core() {
        if (!CoreAPI.initiated || CoreAPI.getInstance() == null) throw starting();

        return CoreAPI.getInstance();
    }

    /**
     * @return the handler, if it has loaded. Otherwise servers are told to try again later.
     */
    static <H extends StoreBacked<?>> H loaded(H handler) {
        if (!handler.isLoaded()) throw starting();

        return handler;
    }

    static String toJson(List<? extends Documented> values) {
        return listToJson(values.stream().map(Documented::toDocument).toList());
    }

    /**
     * The format of every list: {@code {"values": [...]}}.
     */
    static String listToJson(List<Document> values) {
        return BackendJson.toJson(new Document("values", values));
    }

    static ResponseStatusException starting() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "mCore is still starting.");
    }

    static ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }

    /**
     * @param label what the body should be, for the error message, e.g. "tag"
     */
    static <T> T parse(String body, String label, Function<Document, T> parser) {
        try {
            return parser.apply(BackendJson.parse(body));
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Body is not valid (" + label + "): " + e.getMessage());
        }
    }

}
