package dev.minechase.core.api.server.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum ServerType {

    SPRING("Website"),
    JDA("Discord Bot"),
    BUNGEE_CORD("BungeeCord Proxy"),
    VELOCITY("Velocity Proxy"),
    BUKKIT("Minecraft Server"),
    NONE("Unknown");

    private final String displayName;

}
