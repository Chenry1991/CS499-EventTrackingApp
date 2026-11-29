package com.example.eventtrackingapp;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Handles date parsing, formatting, and recurring event calculations.
 * Keeps recurrence calculations separate from database operations
 * and user interface code so they can be reused and tested.
 */
public final class RecurrenceCalculator {

    // Prevents instances of this utility class from being created.
    private RecurrenceCalculator() {
    }

    /**
     * Creates a strict date formatter using the specified pattern.
     * @param pattern the expected date format
     * @return a formatter that rejects invalid dates
     */
    private static SimpleDateFormat formatter(String pattern) {

        // Creates a formatter using a consistent US locale.
        SimpleDateFormat format =
                new SimpleDateFormat(pattern, Locale.US);

        // Prevents the formatter from automatically adjusting invalid dates.
        format.setLenient(false);
        return format;
    }

    /**
     * Parses an ISO date or a legacy application date.
     * Supports yyyy-MM-dd and M/d/yyyy, including MM/dd/yyyy.
     * Years must contain exactly four digits.
     * @param value the date text to parse
     * @return the parsed date, or null if the input is invalid
     */
    public static Date tryParseDate(String value) {

        // Rejects missing or empty date values.
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String input = value.trim();

        // Rejects shortened years and unsupported date formats.
        if (!input.matches("\\d{4}-\\d{2}-\\d{2}") &&
                !input.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
            return null;
        }

        String[] patterns = {
                "yyyy-MM-dd",
                "MM/dd/yyyy"
        };

        for (String pattern : patterns) {

            SimpleDateFormat format = formatter(pattern);
            ParsePosition position = new ParsePosition(0);

            // Attempts to parse the input using the current format.
            Date parsed = format.parse(input, position);

            // Verifies that the entire input was parsed successfully.
            if (parsed != null &&
                    position.getIndex() == input.length()) {
                return parsed;
            }
        }

        // Returns null if none of the supported formats match.
        return null;
    }

    /**
     * Converts a date to the database's ISO format.
     * @param date the date to format
     * @return the date formatted as yyyy-MM-dd
     * @throws IllegalArgumentException if the date is null
     */
    public static String isoDate(Date date) {

        // Prevents a null date from being formatted.
        if (date == null) {
            throw new IllegalArgumentException(
                    "Date cannot be null."
            );
        }

        // Formats the date consistently before database storage.
        return formatter("yyyy-MM-dd").format(date);
    }

    /**
     * Converts a stored date to the application's display format.
     * @param value the stored date text
     * @return the date formatted as MM/dd/yyyy, or the original
     * value if it cannot be parsed
     */
    public static String displayDate(String value) {

        // Converts the stored date into a Date object.
        Date parsed = tryParseDate(value);

        if (parsed == null) {
            return value == null ? "" : value;
        }

        // Formats the date for display within the application.
        return formatter("MM/dd/yyyy").format(parsed);
    }

    /**
     * Checks whether a date belongs to a recurrence pattern.
     * Monthly recurrence uses the original day of the month.
     * If that day does not exist in a month, that month is skipped.
     * @param startDate the original event date
     * @param targetDate the date being checked
     * @param frequency the recurrence frequency: DAILY, WEEKLY, or MONTHLY
     * @return true if the target date is a scheduled occurrence
     */
    public static boolean isOccurrence(
            Date startDate,
            Date targetDate,
            String frequency) {

        // Verifies that all required values are provided.
        if (startDate == null ||
                targetDate == null ||
                frequency == null) {
            return false;
        }

        // Creates Calendar objects to compare the event dates.
        Calendar start = Calendar.getInstance();
        start.setTime(startDate);

        Calendar target = Calendar.getInstance();
        target.setTime(targetDate);

        // Removes the time portion so only the calendar dates are compared.
        clearTime(start);
        clearTime(target);

        // Prevents an occurrence from taking place before the original event date.
        if (target.before(start)) {
            return false;
        }

        // Normalizes the frequency to make comparisons consistent.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        if ("DAILY".equals(normalized)) {
            return true;
        }

        if ("WEEKLY".equals(normalized)) {

            long startDay = toEpochDay(start);
            long targetDay = toEpochDay(target);

            return (targetDay - startDay) % 7 == 0;
        }

        if ("MONTHLY".equals(normalized)) {

            int startDay = start.get(Calendar.DAY_OF_MONTH);
            int targetDay = target.get(Calendar.DAY_OF_MONTH);

            return startDay == targetDay;
        }

        // Rejects unsupported recurrence frequencies.
        return false;
    }

    /**
     * Generates scheduled occurrences within a selected date range.
     * The original event date is included when it falls within
     * the range. An optional end date limits recurrence.
     * Skipped dates are excluded from the results.
     * @param startDate the original event date
     * @param frequency the recurrence frequency: DAILY, WEEKLY, or MONTHLY
     * @param endDate the optional recurrence end date
     * @param rangeStart the first date to display
     * @param rangeEnd the last date to display
     * @param exceptions the skipped occurrence dates in ISO format
     * @return the scheduled dates in ISO format
     */
    public static List<String> generateOccurrences(
            String startDate,
            String frequency,
            String endDate,
            String rangeStart,
            String rangeEnd,
            List<String> exceptions) {

        // Stores the generated occurrence dates.
        List<String> occurrences = new ArrayList<>();

        // Parses the original event date and requested display range.
        Date start = tryParseDate(startDate);
        Date first = tryParseDate(rangeStart);
        Date last = tryParseDate(rangeEnd);

        // Returns an empty list if required dates or recurrence information are invalid.
        if (start == null || first == null || last == null ||
                frequency == null || first.after(last)) {
            return occurrences;
        }

        // Normalizes the frequency before checking supported recurrence types.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        if (!normalized.equals("DAILY") &&
                !normalized.equals("WEEKLY") &&
                !normalized.equals("MONTHLY")) {
            return occurrences;
        }

        Date recurrenceEnd = null;

        if (endDate != null && !endDate.trim().isEmpty()) {

            recurrenceEnd = tryParseDate(endDate);

            // Rejects an invalid end date or one before the original event date.
            if (recurrenceEnd == null ||
                    recurrenceEnd.before(start)) {
                return occurrences;
            }
        }

        // Generates dates at the latter of the original start date or the beginning of the requested display range.
        Calendar current = Calendar.getInstance();
        current.setTime(first.after(start) ? first : start);
        clearTime(current);

        Calendar lastCalendar = Calendar.getInstance();
        lastCalendar.setTime(last);
        clearTime(lastCalendar);

        Calendar endCalendar = null;

        // Converts the optional recurrence end date for comparison.
        if (recurrenceEnd != null) {

            endCalendar = Calendar.getInstance();
            endCalendar.setTime(recurrenceEnd);
            clearTime(endCalendar);
        }

        /*
         * Generates dates only within the requested display range.
         * This avoids an unlimited series for recurring events
         * that have no end date.
         */
        while (!current.after(lastCalendar)) {

            // Stops generating occurrences after the recurrence end date.
            if (endCalendar != null &&
                    current.after(endCalendar)) {
                break;
            }

            // Converts the current calendar date into the ISO storage format.
            Date candidate = current.getTime();
            String candidateIso = isoDate(candidate);

            // Includes the date only if it matches the recurrence pattern and has not been marked as an exception.
            if (isOccurrence(start, candidate, normalized) &&
                    (exceptions == null ||
                     !exceptions.contains(candidateIso))) {

                occurrences.add(candidateIso);
            }

            // Moves forward one calendar day to check the next possible occurrence.
            current.add(Calendar.DAY_OF_MONTH, 1);
        }

        return occurrences;
    }

    /**
     * Removes the time portion of a Calendar value.
     * @param calendar the Calendar whose time values should be cleared
     */
    private static void clearTime(Calendar calendar) {

        // Resets the time values so date comparisons use calendar days only.
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    /**
     * Converts a calendar date to a consistent day number.
     * This allows weekly recurrence to use calendar days
     * rather than elapsed milliseconds across DST changes.
     * @param calendar the calendar date to convert
     * @return the number of days since the Unix epoch
     */
    private static long toEpochDay(Calendar calendar) {

        // Retrieves the calendar date components.
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // Creates a UTC calendar to avoid daylight saving time differences.
        Calendar utc = Calendar.getInstance(
                TimeZone.getTimeZone("UTC")
        );

        // Resets the UTC calendar before assigning the date components.
        utc.clear();
        utc.set(year, month, day);

        // Converts milliseconds into a consistent number of calendar days.
        return utc.getTimeInMillis() / 86400000L;
    }
}