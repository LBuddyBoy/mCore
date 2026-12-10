package dev.minechase.core.api.season;

import dev.lbuddyboy.commons.api.cache.AbstractMapCacheModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.season.model.SeasonVault;
import lombok.Getter;
import org.bson.Document;

import java.util.UUID;

@Getter
public class SeasonVaultHandler extends AbstractMapCacheModule<UUID, String, SeasonVault> {

    public SeasonVaultHandler() {
        super(UUID.class, String.class);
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
        return "SeasonVaults";
    }

    @Override
    public String getKFieldName() {
        return "ownerUUID";
    }

    @Override
    public String getMapKeyFieldName() {
        return "serverName";
    }

    @Override
    public SeasonVault constructValue(Document document) {
        return new SeasonVault(document);
    }

}
