package dev.minechase.core.api.log.model.impl.grant;

import dev.lbuddyboy.commons.api.APIConstants;
import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.log.model.*;
import dev.minechase.core.api.util.TypeTokens;
import lombok.Getter;
import org.bson.Document;

import java.util.List;
import java.util.UUID;

@Getter
public class GrantCreationLog extends CoreLog implements SenderLog, TargetLog, ScopedLog {

    private final Grant grant;

    public GrantCreationLog(Grant grant) {
        super("&6" + grant.getSenderName() + "&e granted &6" + grant.getTargetName() + "&e the &6" + grant.getInitialRankName() + "&e rank.", CoreLogType.GRANT_CREATED);

        this.grant = grant;
    }

    public GrantCreationLog(Document document) {
        super(document);
        this.grant = APIConstants.GSON.fromJson(document.getString("grant"), TypeTokens.GRANT_TYPE_TOKEN.getType());
    }

    @Override
    public String getDisplayMaterial() {
        return "BOOK";
    }

    @Override
    public Document toDocument() {
        Document document = super.toDocument();

        document.put("grant", APIConstants.GSON.toJson(this.grant, TypeTokens.GRANT_TYPE_TOKEN.getType()));

        return document;
    }

    @Override
    public List<String> getLog() {
        List<String> log = super.getLog();

        for (String s : this.grant.getFancyBreakDown()) {
            log.add(" " + s);
        }

        log.add("&7&m-----------------------");

        return log;
    }

    @Override
    public UUID getSenderUUID() {
        return this.grant.getSenderUUID();
    }

    @Override
    public String getSentOn() {
        return this.grant.getSentOn();
    }

    @Override
    public UUID getTargetUUID() {
        return this.grant.getTargetUUID();
    }

}
