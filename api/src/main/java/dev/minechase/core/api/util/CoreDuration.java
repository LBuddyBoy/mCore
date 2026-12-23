package dev.minechase.core.api.util;

import dev.lbuddyboy.commons.api.util.TimeDuration;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A time typed by a person, such as "30s", "7d", "1d12h", "1mo" (30 days), "1y" or "perm".
 * <p>
 * Commons' own reader looks for a number and one letter anywhere in the text, so it reads "1mo" as 1 minute and "5mods"
 * as 5 minutes. This one only accepts text that is a time as a whole.
 */
public class CoreDuration extends TimeDuration {

    private static final String UNIT = "(\\d+)(months?|mo|minutes?|mins?|m|seconds?|secs?|s|hours?|hrs?|h|days?|d|weeks?|w|years?|yrs?|y)";
    private static final Pattern TIME = Pattern.compile("(?:" + UNIT + ")+", Pattern.CASE_INSENSITIVE);
    private static final Pattern PART = Pattern.compile(UNIT, Pattern.CASE_INSENSITIVE);

    private static final long SECOND = 1000L, MINUTE = 60 * SECOND, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
    private static final long MAX = 50 * 365 * DAY;

    private final long millis;

    /**
     * @throws IllegalArgumentException with a message for the person who typed it, if it isn't a time or is too long
     */
    public CoreDuration(String input) {
        super(input);

        this.millis = read(input);
    }

    /**
     * Whether the text is meant as a time. It may still be too long to use.
     */
    public static boolean isTime(String input) {
        return input.equalsIgnoreCase("perm") || TIME.matcher(input).matches();
    }

    /**
     * @return milliseconds, or {@link Long#MAX_VALUE} for "perm"
     */
    @Override
    public long transform() {
        return this.millis;
    }

    private static long read(String input) {
        String text = input == null ? "" : input.replaceAll("\\s+", "");

        if (!isTime(text)) throw new IllegalArgumentException("'" + input + "' isn't a time. Use something like 30m, 7d, 1mo or perm.");
        if (text.equalsIgnoreCase("perm")) return Long.MAX_VALUE;

        Matcher matcher = PART.matcher(text);
        long total = 0;

        try {
            while (matcher.find()) {
                total = Math.addExact(total, Math.multiplyExact(Long.parseLong(matcher.group(1)), unitMillis(matcher.group(2).toLowerCase())));
            }
        } catch (ArithmeticException | NumberFormatException exception) {
            total = Long.MAX_VALUE;
        }

        if (total > MAX) throw new IllegalArgumentException("That time is too long. The most is 50 years, or use perm.");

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
