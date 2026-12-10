package dev.minechase.core.api.season.model;

import dev.lbuddyboy.commons.api.APIConstants;
import dev.lbuddyboy.commons.api.util.Documented;
import dev.minechase.core.api.util.TypeTokens;
import lombok.Getter;
import org.bson.Document;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
public class SeasonWrapped extends Documented {

    private final UUID id, ownerUUID;
    private final int seasonNumber;
    private final String seasonName, serverName;
    private final Map<String, SeasonStatistic> statistics = new HashMap<>();

    public SeasonWrapped(UUID ownerUUID, int seasonNumber, String seasonName, String serverName) {
        this.id = UUID.randomUUID();
        this.ownerUUID = ownerUUID;
        this.seasonNumber = seasonNumber;
        this.seasonName = seasonName;
        this.serverName = serverName;
    }

    public SeasonWrapped(Document document) {
        this.id = UUID.fromString(document.getString("id"));
        this.ownerUUID = UUID.fromString(document.getString("ownerUUID"));
        this.seasonNumber = document.getInteger("seasonNumber");
        this.seasonName = document.getString("seasonName");
        this.serverName = document.getString("serverName");
        this.statistics.putAll(APIConstants.GSON.fromJson(document.getString("statistics"), TypeTokens.SEASON_STATISTIC_TOKEN.getType()));
    }

    @Override
    public Document toDocument() {
        return new Document()
                .append("id", this.id.toString())
                .append("ownerUUID", this.ownerUUID.toString())
                .append("seasonNumber", this.seasonNumber)
                .append("seasonName", this.seasonName)
                .append("serverName", this.serverName)
                .append("statistics", APIConstants.GSON.toJson(this.statistics, TypeTokens.SEASON_STATISTIC_TOKEN.getType()));
    }
}
