package dev.minechase.core.api.tag;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.api.IScoped;
import dev.minechase.core.api.tag.model.KillTag;
import dev.minechase.core.api.tag.model.Tag;
import lombok.Getter;
import org.bson.Document;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Getter
public class KillTagHandler implements IModule {

    private final Map<UUID, KillTag> tags;
    private MongoCollection<Document> collection;

    public KillTagHandler() {
        this.tags = new HashMap<>();
    }

    @Override
    public void load() {
        this.collection = CoreAPI.getInstance().getMongoHandler().getDatabase().getCollection("KillTags");

        for (Document document : this.collection.find()) {
            KillTag tag = new KillTag(document);

            this.tags.put(tag.getId(), tag);
        }
    }

    @Override
    public void unload() {

    }

    public KillTag getTag(String name) {
        return this.tags.values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public KillTag getLocalTag(String name) {
        return this.getLocalTags().values().stream().filter(tag -> tag.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Map<UUID, KillTag> getLocalTags() {
        return this.tags.values().stream().filter(IScoped::isValidLocal).collect(Collectors.toMap(
                KillTag::getId,
                tag -> tag
        ));
    }

    public void updateTag(KillTag tag) {
        this.tags.put(tag.getId(), tag);
    }

    public void removeTag(KillTag tag) {
        this.tags.remove(tag.getId());
    }

    public void deleteTag(KillTag tag) {
        this.collection.deleteOne(Filters.eq("id", tag.getId().toString()));
    }

    public void saveTag(KillTag tag) {
        this.collection.replaceOne(Filters.eq("id", tag.getId().toString()), tag.toDocument(), new ReplaceOptions().upsert(true));
    }

}
