package dev.minechase.core.api.season.model;

import dev.lbuddyboy.commons.api.util.Documented;
import lombok.Getter;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
public class SeasonVault extends Documented {

    private final UUID id, ownerUUID;
    private final String serverName;
    private final List<String> base64Items = new ArrayList<>();

    public SeasonVault(UUID ownerUUID, String serverName) {
        this.id = UUID.randomUUID();
        this.ownerUUID = ownerUUID;
        this.serverName = serverName;
    }

    public SeasonVault(Document document) {
        this.id = UUID.fromString(document.getString("id"));
        this.ownerUUID = UUID.fromString(document.getString("ownerUUID"));
        this.serverName = document.getString("serverName");
        this.base64Items.addAll(document.getList("base64Items", String.class));
    }

    @Override
    public Document toDocument() {
        return new Document()
                .append("id", this.id.toString())
                .append("ownerUUID", this.ownerUUID.toString())
                .append("serverName", this.serverName)
                .append("base64Items", this.base64Items)
                ;
    }

}
