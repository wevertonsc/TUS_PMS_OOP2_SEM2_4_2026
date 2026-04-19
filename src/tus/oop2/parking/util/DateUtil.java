package tus.oop2.parking.util;

import java.time.*;
import java.time.format.*;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * DATE/TIME API (Fundamentals) + LOCALISATION (Advanced)
 * Provides formatting and calculation utilities using java.time.*.
 */
public class DateUtil {

    // LOCALISATION: formatter adapts to the active locale
    private static DateTimeFormatter buildFormatter(Locale locale) {
        return DateTimeFormatter
                .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(locale);
    }

    private static final DateTimeFormatter ISO_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // ─── Formatting ──────────────────────────────────────────────────────────

    /** Formats using the fixed ISO-style pattern (used in reports). */
    public static String formatDateTime(LocalDateTime dt) {
        return dt.format(ISO_FORMATTER);
    }

    /** Formats using the locale-aware formatter (LOCALISATION). */
    public static String formatLocalized(LocalDateTime dt, Locale locale) {
        return dt.format(buildFormatter(locale));
    }

    // ─── Calculation ──────────────────────────────────────────────────────────

    public static long getHoursBetween(LocalDateTime start, LocalDateTime end) {
        return ChronoUnit.HOURS.between(start, end);
    }

    public static boolean isWeekend(LocalDateTime dt) {
        var day = dt.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    /** Returns a human-readable duration string. */
    public static String humanDuration(LocalDateTime start, LocalDateTime end) {
        var d = Duration.between(start, end);
        long h = d.toHours();
        long m = d.toMinutesPart();
        return h + "h " + m + "m";
    }

    /** Parses using the fixed pattern. */
    public static LocalDateTime parseDateTime(String s) {
        return LocalDateTime.parse(s, ISO_FORMATTER);
    }
}
