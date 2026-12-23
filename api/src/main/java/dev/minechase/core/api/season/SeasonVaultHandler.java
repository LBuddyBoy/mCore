package dev.minechase.core.api.season;

import dev.minechase.core.api.season.model.SeasonVault;
import dev.minechase.core.api.season.packet.SeasonVaultUpdatePacket;
import dev.minechase.core.api.season.store.MongoSeasonStore;
import dev.minechase.core.api.season.store.SeasonStore;
import org.bson.Document;

public class SeasonVaultHandler extends SeasonHandler<String, SeasonVault> {

    public SeasonVaultHandler() {
        this(new MongoSeasonStore<>("SeasonVaults", "serverName", SeasonVault::new, SeasonVaultUpdatePacket::saved));
    }

    public SeasonVaultHandler(SeasonStore<SeasonVault> store) {
        super(String.class, store);
    }

    @Override
    public String getCollectionName() {
        return "SeasonVaults";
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
