package dev.minechase.core.bukkit.settings.model.impl;

import dev.minechase.core.bukkit.settings.model.ISetting;

public class ChatSpySetting implements ISetting {

    @Override
    public String getId() {
        return "chat_spy";
    }

    @Override
    public int getPriority() {
        return -1;
    }

    @Override
    public boolean getDefault() {
        return false;
    }

    @Override
    public String getDisplayName() {
        return "Chat Spy";
    }

    @Override
    public String getPrimaryColor() {
        return "&5";
    }

    @Override
    public String getSecondaryColor() {
        return "&d";
    }

    @Override
    public String getDisplayMaterial() {
        return "MAGENTA_DYE";
    }

    @Override
    public String getDescription() {
        return "Toggles your ability to speak in admin chat.";
    }

    @Override
    public String getPermission() {
        return "core.command.chatspy";
    }

}
