package dev.minechase.core.bukkit.command.impl.punishment;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What staff typed after the player's name: an optional time, then the reason.
 * <p>
 * Only a first word such as "30s", "7d" or "1d12h" (or "perm") is a time. Anything else, such as "3 warnings", is
 * part of the reason. Commons' TimeDuration isn't used, because it reads "5mods" as 5 minutes and "1mo" as 1 minute.
 *
 * @param duration in milliseconds, or {@link Long#MAX_VALUE} for permanent
 * @param timed    whether a time was typed, "perm" included
 */
public record PunishmentInput(long duration, boolean timed, String reason, boolean silent) {

    private static final String SILENT_FLAG = "-s";
    private static final String UNIT = "(\\d+)(months?|mo|minutes?|mins?|m|seconds?|secs?|s|hours?|hrs?|h|days?|d|weeks?|w|years?|yrs?|y)";
    private static final Pattern TIME = Pattern.compile("(?:" + UNIT + ")+", Pattern.CASE_INSENSITIVE);
    private static final Pattern PART = Pattern.compile(UNIT, Pattern.CASE_INSENSITIVE);

    private static final long SECOND = 1000L, MINUTE = 60 * SECOND, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
    private static final long MAX_DURATION = 50 * 365 * DAY;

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

        if (words[0].equalsIgnoreCase("perm")) return new PunishmentInput(Long.MAX_VALUE, true, flag + rest, silent);
        if (TIME.matcher(words[0]).matches()) return new PunishmentInput(readTime(words[0]), true, flag + rest, silent);

        return new PunishmentInput(Long.MAX_VALUE, false, flag + text, silent);
    }

    public boolean isPermanent() {
        return this.duration == Long.MAX_VALUE;
    }

    public boolean hasReason() {
        return !this.reason.isBlank();
    }

    private static long readTime(String word) {
        Matcher matcher = PART.matcher(word);
        long total = 0;

        try {
            while (matcher.find()) {
                total = Math.addExact(total, Math.multiplyExact(Long.parseLong(matcher.group(1)), unitMillis(matcher.group(2).toLowerCase())));
            }
        } catch (ArithmeticException | NumberFormatException exception) {
            total = Long.MAX_VALUE;
        }

        if (total == 0) throw new IllegalArgumentException("The time must be longer than 0.");
        if (total > MAX_DURATION) throw new IllegalArgumentException("That time is too long. Leave it out to make it permanent.");

        return total;
    }

    private static long unitMillis(String unit) {
        if (unit.startsWith("mo")) return 30 * DAY;

        return switch (unit.charAt(0)) {
            case 's' -> SECOND;
            case 'm' -> MINUTE;
            case 'h' -> HOUR;
            case 'd' -> DAY;
            case 'w' -> 7 * DAY;
            default -> 365 * DAY;
        };
    }

}
