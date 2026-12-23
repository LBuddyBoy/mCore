package dev.minechase.core.api.tag;

import dev.minechase.core.api.backend.document.DocumentStore;
import dev.minechase.core.api.backend.document.MongoDocumentStore;
import dev.minechase.core.api.backend.document.ScopedDocumentHandler;
import dev.minechase.core.api.tag.model.Tag;
import dev.minechase.core.api.tag.packet.TagDeletePacket;
import dev.minechase.core.api.tag.packet.TagUpdatePacket;

import java.util.Map;
import java.util.UUID;

public class TagHandler extends ScopedDocumentHandler<Tag> {

    public TagHandler() {
        this(new MongoDocumentStore<>("Tags", Tag::new, TagUpdatePacket::new, TagDeletePacket::new));
    }

    public TagHandler(DocumentStore<Tag> store) {
        super("tags", store, Tag::new);
    }

    public Map<UUID, Tag> getTags() {
        return this.getValues();
    }

    public Tag getTag(String name) {
        return this.findByName(name);
    }

    public Tag getLocalTag(String name) {
        return this.findLocalByName(name);
    }

    public Map<UUID, Tag> getLocalTags() {
        return this.findLocal();
    }

}
