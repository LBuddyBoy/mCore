package dev.minechase.core.client;

import dev.minechase.core.api.backend.BackendJson;
import dev.minechase.core.api.backend.BackendStore;
import org.bson.Document;
import retrofit2.Response;

import java.util.List;
import java.util.function.Function;

/**
 * A store that reads and saves through the backend API. The backend saves to Mongo and sends the packets.
 *
 * @param <S> the Retrofit interface with the system's routes
 */
public abstract class ApiStore<S> implements BackendStore {

    protected final S service;

    protected ApiStore(BackendClient client, Class<S> service) {
        this.service = client.create(service);
    }

    @Override
    public final String getSource() {
        return BackendClient.SOURCE;
    }

    @Override
    public final boolean ownsData() {
        return false;
    }

    /**
     * @throws BackendException if the backend refused the request
     */
    protected static Document parse(Response<String> response) {
        return BackendJson.parse(BackendException.check(response));
    }

    /**
     * Reads a {@code {"values": [...]}} answer.
     */
    protected static <V> List<V> parseList(Response<String> response, Function<Document, V> parser) {
        return parse(response).getList("values", Document.class).stream().map(parser).toList();
    }

    /**
     * @return the first value of a {@code {"values": [...]}} answer, or null if it is empty
     */
    protected static <V> V parseFirst(Response<String> response, Function<Document, V> parser) {
        List<V> values = parseList(response, parser);

        return values.isEmpty() ? null : values.getFirst();
    }

}
