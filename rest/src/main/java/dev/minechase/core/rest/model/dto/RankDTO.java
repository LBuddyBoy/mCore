package dev.minechase.core.rest.model.dto;

import dev.minechase.core.api.api.IExpirable;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.rank.model.Rank;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
public class RankDTO {

    private final UUID id;
    private String name, prefix, suffix, displayName, primaryColor, secondaryColor;
    private boolean staffRank;
    private final List<String> permissions = new ArrayList<>();
    private final List<String> scopes = new ArrayList<>();

    public RankDTO(Rank rank) {
        this.id = rank.getId();
        this.name = rank.getName();
        this.prefix = rank.getPrefix();
        this.suffix = rank.getSuffix();
        this.displayName = rank.getDisplayName().replaceAll("(?i)[§&][0-9A-FK-OR]|[§&]x(?:[§&][0-9A-F]){6}|&#[0-9A-Fa-f]{6}", "");
        this.primaryColor = rank.getPrimaryColor();
        this.secondaryColor = rank.getSecondaryColor();
        this.staffRank = rank.isStaffRank();
        this.permissions.addAll(rank.getCombinedLocalPermissions().stream().filter(IExpirable::isActive).map(ScopedPermission::getPermissionNode).toList());
    }


}
