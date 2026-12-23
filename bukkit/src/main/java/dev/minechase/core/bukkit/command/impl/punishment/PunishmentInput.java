package dev.minechase.core.bukkit.command.impl.punishment;

import dev.minechase.core.api.util.CoreDuration;

/**
 * What staff typed after the player's name: an optional time, then the reason.
 * <p>
 * Only a first word such as "30s", "7d" or "1d12h" (or "perm") is a time. Anything else, such as "3 warnings", is
 * part of the reason.
 *
 * @param duration in milliseconds, or {@link Long#MAX_VALUE} for permanent
 * @param timed    whether a time was typed, "perm" included
 */
public record PunishmentInput(long duration, boolean timed, String reason, boolean silent) {

    private static final String SILENT_FLAG = "-s";

    /**
     * @throws IllegalArgumentException with a message for the sender, if the time is zero or too long
     */
    public static PunishmentInput parse(String input) {
        String text = input == null ? "" : input.trim();
        boolean silent = text.contains(SILENT_FLAG);
        String flag = "";

        // "/ban Steve -s 7d reason" should not turn into a permanent ban.
        if (text.startsWith(SILENT_FLAG + " ")) {
            flag = SILENT_FLAG + " ";
            text = text.substring(flag.length()).trim();
        }

        String[] words = text.split("\\s+", 2);
        String rest = words.length > 1 ? words[1] : "";

        if (CoreDuration.isTime(words[0])) {
            long duration = new CoreDuration(words[0]).transform();

            if (duration == 0) throw new IllegalArgumentException("The time must be longer than 0.");

            return new PunishmentInput(duration, true, flag + rest, silent);
        }

        return new PunishmentInput(Long.MAX_VALUE, false, flag + text, silent);
    }

    public boolean isPermanent() {
        return this.duration == Long.MAX_VALUE;
    }

    public boolean hasReason() {
        return !this.reason.isBlank();
    }

}
