package dev.minechase.core.api.backend;

import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

/**
 * The JSON format the backend API and its clients exchange models in.
 * <p>
 * Models already turn themselves into a {@link Document} for Mongo and back, so the API sends that
 * document as JSON. Extended JSON keeps number types (long vs int) intact, so {@code new Rank(document)}
 * on the other side reads exactly what Mongo would have given it.
 */
public final class BackendJson {

    private static final JsonWriterSettings SETTINGS = JsonWriterSettings.builder()
            .outputMode(JsonMode.EXTENDED)
            .build();

    private BackendJson() {
    }

    public static String toJson(Document document) {
        return document.toJson(SETTINGS);
    }

    public static Document parse(String json) {
        return Document.parse(json);
    }

}
