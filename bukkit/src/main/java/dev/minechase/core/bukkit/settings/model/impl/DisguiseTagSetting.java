package dev.minechase.core.bukkit.settings.model.impl;

import dev.minechase.core.bukkit.settings.model.ISetting;

public class DisguiseTagSetting implements ISetting {

    @Override
    public String getId() {
        return "disguise_tag";
    }

    @Override
    public int getPriority() {
        return 110;
    }

    @Override
    public boolean getDefault() {
        return false;
    }

    @Override
    public String getDisplayName() {
        return "Disguise Tag";
    }

    @Override
    public String getPrimaryColor() {
        return "&3";
    }

    @Override
    public String getSecondaryColor() {
        return "&b";
    }

    @Override
    public String getDisplayMaterial() {
        return "NAME_TAG";
    }

    @Override
    public String getDescription() {
        return "Toggles your tag being visible in chat while you are disguised.";
    }

    @Override
    public String getPermission() {
        return "core.command.disguise";
    }

}
