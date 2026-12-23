package dev.minechase.core.bukkit.settings.model.impl;

import dev.minechase.core.bukkit.settings.model.ISetting;

public class DisguisePrefixSetting implements ISetting {

    @Override
    public String getId() {
        return "disguise_prefix";
    }

    @Override
    public int getPriority() {
        return 120;
    }

    @Override
    public boolean getDefault() {
        return false;
    }

    @Override
    public String getDisplayName() {
        return "Disguise Prefix";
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
        return "OAK_SIGN";
    }

    @Override
    public String getDescription() {
        return "Toggles your prefix being visible in chat while you are disguised.";
    }

    @Override
    public String getPermission() {
        return "core.command.disguise";
    }

}
