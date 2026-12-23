package dev.minechase.core.api.server;

import dev.minechase.core.api.CoreAPI;

import java.util.*;

/**
 * Server groups decide which grants, permissions, tags and prefixes work on a server: a scope is active on every
 * server that has a group with the same name.
 * <p>
 * Group and scope names are always written in uppercase. Comparing them still ignores case, so names saved
 * in lowercase before that rule keep working.
 */
public final class ServerGroups {

    public static final String GLOBAL = "GLOBAL";
    public static final String HUBS = "HUBS";
    public static final String GAME = "GAME";

    /**
     * Groups that can always be picked, even when no server uses them yet.
     */
    public static final List<String> PRESETS = List.of(GLOBAL, HUBS, GAME);

    private ServerGroups() {
    }

    public static String normalize(String name) {
        return name.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * @return the names in uppercase, without blanks or duplicates, in their original order
     */
    public static List<String> normalize(Collection<String> names) {
        Set<String> normalized = new LinkedHashSet<>();

        for (String name : names) {
            if (name != null && !name.isBlank()) normalized.add(normalize(name));
        }

        return new ArrayList<>(normalized);
    }

    /**
     * @return the groups a server gets when its config doesn't list any
     */
    public static List<String> getDefaults(boolean hub) {
        return new ArrayList<>(List.of(GLOBAL, hub ? HUBS : GAME));
    }

    /**
     * @return the presets, followed by every other group some server uses
     */
    public static List<String> getAvailable() {
        List<String> groups = new ArrayList<>(PRESETS);

        groups.addAll(CoreAPI.getGroups());

        return normalize(groups);
    }

}
