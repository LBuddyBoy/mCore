package dev.minechase.core.api.server.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum ServerStatus {

    OFFLINE("&c&lOFFLINE", "OFFLINE", "<red><b>OFFLINE</b></red>"),
    ONLINE("&a&lONLINE", "ONLINE", "<green><b></b>ONLINE</green>"),
    PAUSED("&b&lPAUSED", "QUEUE PAUSED", "<aqua><b></b>QUEUE PAUSED</aqua>"),
    WHITELISTED("&e&lWHITELISTED", "WHITELISTED", "<yellow><b>WHITELISTED</b></yellow>");

    private final String displayName;
    private final String hytaleRawName;
    private final String hytaleName;

}
