package dev.minechase.core.api.prefix;

import dev.minechase.core.api.backend.document.DocumentStore;
import dev.minechase.core.api.backend.document.MongoDocumentStore;
import dev.minechase.core.api.backend.document.ScopedDocumentHandler;
import dev.minechase.core.api.prefix.model.Prefix;
import dev.minechase.core.api.prefix.packet.PrefixDeletePacket;
import dev.minechase.core.api.prefix.packet.PrefixUpdatePacket;

import java.util.Map;
import java.util.UUID;

public class PrefixHandler extends ScopedDocumentHandler<Prefix> {

    public PrefixHandler() {
        this(new MongoDocumentStore<>("Prefixes", Prefix::new, PrefixUpdatePacket::new, PrefixDeletePacket::new));
    }

    public PrefixHandler(DocumentStore<Prefix> store) {
        super("prefixes", store, Prefix::new);
    }

    public Map<UUID, Prefix> getPrefixes() {
        return this.getValues();
    }

    public Prefix getPrefix(String name) {
        return this.findByName(name);
    }

    public Prefix getLocalPrefix(String name) {
        return this.findLocalByName(name);
    }

    public Map<UUID, Prefix> getLocalPrefixes() {
        return this.findLocal();
    }

}
