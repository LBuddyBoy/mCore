package dev.minechase.core.api.backend.document;

import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.api.ScopedModel;
import org.bson.Document;

import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A {@link DocumentHandler} for models with a name and scopes: ranks, tags, kill tags and prefixes.
 */
public abstract class ScopedDocumentHandler<T extends Documented & ScopedModel> extends DocumentHandler<T> {

    /**
     * @param label plural name for logs, e.g. "tags"
     */
    protected ScopedDocumentHandler(String label, DocumentStore<T> store, Function<Document, T> parser) {
        super(label, store, parser);
    }

    protected T findByName(String name) {
        return this.getValues().values().stream().filter(value -> value.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    protected T findLocalByName(String name) {
        return this.getValues().values().stream().filter(IScoped::isValidLocal).filter(value -> value.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    protected Map<UUID, T> findLocal() {
        return this.getValues().values().stream().filter(IScoped::isValidLocal).collect(Collectors.toMap(ScopedModel::getId, value -> value));
    }

}
