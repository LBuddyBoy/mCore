package dev.minechase.core.api.log.model.impl.permission;

import dev.lbuddyboy.commons.api.APIConstants;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.log.model.*;
import dev.minechase.core.api.util.TypeTokens;
import lombok.Getter;
import org.bson.Document;

import java.util.List;
import java.util.UUID;

@Getter
public class PermissionCreationLog extends CoreLog implements SenderLog, TargetLog, ScopedLog {

    private final ScopedPermission permission;

    public PermissionCreationLog(ScopedPermission permission) {
        super("&6" + permission.getSenderName() + "&e granted &6" + permission.getTargetName() + "&e the &6" + permission.getPermissionNode() + "&e permission.", CoreLogType.PERMISSION_CREATED);

        this.permission = permission;
    }

    public PermissionCreationLog(Document document) {
        super(document);
        this.permission = APIConstants.GSON.fromJson(document.getString("permission"), TypeTokens.SCOPED_PERMISSION_TYPE_TOKEN.getType());
    }

    @Override
    public String getDisplayMaterial() {
        return "GOLD_NUGGET";
    }

    @Override
    public Document toDocument() {
        Document document = super.toDocument();

        document.put("permission", APIConstants.GSON.toJson(this.permission, TypeTokens.SCOPED_PERMISSION_TYPE_TOKEN.getType()));

        return document;
    }

    @Override
    public List<String> getLog() {
        List<String> log = super.getLog();

        for (String s : this.permission.getFancyBreakDown()) {
            log.add(" " + s);
        }

        log.add("&7&m-----------------------");

        return log;
    }

    @Override
    public UUID getSenderUUID() {
        return this.permission.getSenderUUID();
    }

    @Override
    public String getSentOn() {
        return this.permission.getServer();
    }

    @Override
    public UUID getTargetUUID() {
        return this.permission.getTargetUUID();
    }

}
