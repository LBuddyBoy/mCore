package dev.minechase.core.api.season;

import dev.minechase.core.api.season.model.SeasonWrapped;
import dev.minechase.core.api.season.packet.SeasonWrappedUpdatePacket;
import dev.minechase.core.api.season.store.MongoSeasonStore;
import dev.minechase.core.api.season.store.SeasonStore;
import org.bson.Document;

import java.util.UUID;

public class SeasonWrappedHandler extends SeasonHandler<UUID, SeasonWrapped> {

    public SeasonWrappedHandler() {
        this(new MongoSeasonStore<>("SeasonWrapped", "id", SeasonWrapped::new, SeasonWrappedUpdatePacket::saved));
    }

    public SeasonWrappedHandler(SeasonStore<SeasonWrapped> store) {
        super(UUID.class, store);
    }

    @Override
    public String getCollectionName() {
        return "SeasonWrapped";
    }

    @Override
    public String getMapKeyFieldName() {
        return "id";
    }

    @Override
    public SeasonWrapped constructValue(Document document) {
        return new SeasonWrapped(document);
    }

}
