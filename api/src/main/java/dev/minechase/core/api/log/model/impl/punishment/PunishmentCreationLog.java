package dev.minechase.core.api.log.model.impl.punishment;

import dev.lbuddyboy.commons.api.APIConstants;
import dev.minechase.core.api.log.model.*;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.util.TypeTokens;
import lombok.Getter;
import org.bson.Document;

import java.util.List;
import java.util.UUID;

@Getter
public class PunishmentCreationLog extends CoreLog implements SenderLog, TargetLog, ScopedLog {

    private final Punishment punishment;

    public PunishmentCreationLog(String text, Punishment punishment) {
        super(text, CoreLogType.PUNISHMENT_CREATED);

        this.punishment = punishment;
    }

    public PunishmentCreationLog(Document document) {
        super(document);
        this.punishment = APIConstants.GSON.fromJson(document.getString("punishment"), TypeTokens.PUNISHMENT_TYPE_TOKEN.getType());
    }

    @Override
    public String getDisplayMaterial() {
        return "RED_DYE";
    }

    @Override
    public Document toDocument() {
        Document document = super.toDocument();

        document.put("punishment", APIConstants.GSON.toJson(this.punishment, TypeTokens.PUNISHMENT_TYPE_TOKEN.getType()));

        return document;
    }

    @Override
    public List<String> getLog() {
        List<String> log = super.getLog();

        for (String s : this.punishment.getFancyBreakDown()) {
            log.add(" " + s);
        }

        log.add("&7&m-----------------------");

        return log;
    }

    @Override
    public UUID getSenderUUID() {
        return this.punishment.getSenderUUID();
    }

    @Override
    public String getSentOn() {
        return this.punishment.getServer();
    }

    @Override
    public UUID getTargetUUID() {
        return this.punishment.getTargetUUID();
    }

}
