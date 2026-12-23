package dev.minechase.core.api.tag;

import dev.minechase.core.api.backend.document.DocumentStore;
import dev.minechase.core.api.backend.document.MongoDocumentStore;
import dev.minechase.core.api.backend.document.ScopedDocumentHandler;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.packet.KillTagDeletePacket;
import dev.minechase.core.api.tag.packet.KillTagUpdatePacket;

import java.util.Map;
import java.util.UUID;

public class KillTagHandler extends ScopedDocumentHandler<KillTag> {

    public KillTagHandler() {
        this(new MongoDocumentStore<>("KillTags", KillTag::new, KillTagUpdatePacket::new, KillTagDeletePacket::new));
    }

    public KillTagHandler(DocumentStore<KillTag> store) {
        super("kill tags", store, KillTag::new);
    }

    public Map<UUID, KillTag> getTags() {
        return this.getValues();
    }

    public KillTag getTag(String name) {
        return this.findByName(name);
    }

    public KillTag getLocalTag(String name) {
        return this.findLocalByName(name);
    }

    public Map<UUID, KillTag> getLocalTags() {
        return this.findLocal();
    }

}
