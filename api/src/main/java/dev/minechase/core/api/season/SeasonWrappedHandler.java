package dev.minechase.core.api.season;

import dev.lbuddyboy.commons.api.cache.AbstractMapCacheModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.season.model.SeasonWrapped;
import lombok.Getter;
import org.bson.Document;

import java.util.UUID;

@Getter
public class SeasonWrappedHandler extends AbstractMapCacheModule<UUID, UUID, SeasonWrapped> {

    public SeasonWrappedHandler() {
        super(UUID.class, UUID.class);
    }

    @Override
    public void load() {
        this.mongoClient = CoreAPI.getInstance().getMongoHandler().getClient();
        super.load();
    }

    @Override
    public String getDatabaseName() {
        return CoreAPI.getInstance().getMongoHandler().getDatabaseName();
    }

    @Override
    public String getCollectionName() {
        return "SeasonWrapped";
    }

    @Override
    public String getKFieldName() {
        return "ownerUUID";
    }

    @Override
    public String getMapKeyFieldName() {
        return "id";
    }

    @Override
    public UUID constructMapKey(Document document) {
        return UUID.fromString(document.getString("id"));
    }

    @Override
    public SeasonWrapped constructValue(Document document) {
        return new SeasonWrapped(document);
    }

}
