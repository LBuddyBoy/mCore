package dev.minechase.core.api.webhook.model.impl;

import dev.minechase.core.api.webhook.model.IDiscordWebhook;

public class GrantWebhook implements IDiscordWebhook {

    @Override
    public String getId() {
        return "grant";
    }

    @Override
    public String getURL() {
        return "";
    }

    @Override
    public String getHexColor() {
        return "";
    }

}
