package com.example.eventtrackingapp;

// Imports ParsePosition to track how much of a date string was parsed.
import java.text.ParsePosition;

// Imports SimpleDateFormat to parse and format dates.
import java.text.SimpleDateFormat;

// Imports ArrayList to store generated occurrence dates.
import java.util.ArrayList;

// Imports Calendar to perform date calculations and comparisons.
import java.util.Calendar;

// Imports Date to represent parsed event dates.
import java.util.Date;

// Imports List to work with occurrence dates and exceptions.
import java.util.List;

// Imports Locale to maintain consistent formatting and capitalization.
import java.util.Locale;

// Imports TimeZone to perform date calculations using UTC.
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
        // For example, February 30 will be rejected instead of adjusted.
        format.setLenient(false);

        // Returns the configured date formatter.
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

            // Returns null because there is no valid date to parse.
            return null;
        }

        // Removes leading and trailing spaces from the date string.
        String input = value.trim();

        // Rejects shortened years and unsupported date formats.
        // Requires four-digit years in both supported formats.
        if (!input.matches("\\d{4}-\\d{2}-\\d{2}") &&
                !input.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {

            // Returns null when the date does not match a supported format.
            return null;
        }

        // Defines the supported date formats.
        String[] patterns = {

                // Supports the ISO format used for database storage.
                "yyyy-MM-dd",

                // Supports the date format used by the application.
                "MM/dd/yyyy"
        };

        // Attempts to parse the date using each supported format.
        for (String pattern : patterns) {

            // Creates a strict formatter for the current date pattern.
            SimpleDateFormat format = formatter(pattern);

            // Starts parsing at the beginning of the date string.
            ParsePosition position = new ParsePosition(0);

            // Attempts to parse the input using the current format.
            Date parsed = format.parse(input, position);

            // Verifies that the entire input was parsed successfully.
            // Prevents partially parsed dates from being accepted.
            if (parsed != null &&
                    position.getIndex() == input.length()) {

                // Returns the successfully parsed date.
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

            // Throws an exception because a valid date is required.
            throw new IllegalArgumentException(
                    "Date cannot be null."
            );
        }

        // Formats the date consistently before database storage.
        // Uses yyyy-MM-dd to support date comparisons and sorting.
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

        // Checks whether the stored date could be parsed.
        if (parsed == null) {

            // Returns an empty string if the original value is null.
            // Otherwise, returns the original date text.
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

            // Returns false because the recurrence cannot be evaluated.
            return false;
        }

        // Creates Calendar objects to compare the event dates.

        // Creates a calendar for the original event date.
        Calendar start = Calendar.getInstance();

        // Sets the calendar to the original event date.
        start.setTime(startDate);

        // Creates a calendar for the date being checked.
        Calendar target = Calendar.getInstance();

        // Sets the calendar to the target date.
        target.setTime(targetDate);

        // Removes the time portion so only the calendar dates are compared.

        // Removes the time values from the original event date.
        clearTime(start);

        // Removes the time values from the target date.
        clearTime(target);

        // Prevents an occurrence from taking place before the original event date.
        if (target.before(start)) {

            // Returns false because the recurring series has not started.
            return false;
        }

        // Normalizes the frequency to make comparisons consistent.
        // Removes extra spaces and converts the frequency to uppercase.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        // Checks whether the event repeats daily.
        if ("DAILY".equals(normalized)) {

            // Every date on or after the start date matches daily recurrence.
            return true;
        }

        // Checks whether the event repeats weekly.
        if ("WEEKLY".equals(normalized)) {

            // Converts the original event date into a calendar day number.
            long startDay = toEpochDay(start);

            // Converts the target date into a calendar day number.
            long targetDay = toEpochDay(target);

            // Calculates the number of days between the two dates.
            // A remainder of zero means the dates are a multiple of seven days apart.
            return (targetDay - startDay) % 7 == 0;
        }

        // Checks whether the event repeats monthly.
        if ("MONTHLY".equals(normalized)) {

            // Retrieves the original event's day of the month.
            int startDay = start.get(Calendar.DAY_OF_MONTH);

            // Retrieves the target date's day of the month.
            int targetDay = target.get(Calendar.DAY_OF_MONTH);

            // Returns true when both dates fall on the same day of the month.
            // Months without the original day are skipped.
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

        // Converts the original event start date into a Date object.
        Date start = tryParseDate(startDate);

        // Converts the first date of the requested range into a Date object.
        Date first = tryParseDate(rangeStart);

        // Converts the last date of the requested range into a Date object.
        Date last = tryParseDate(rangeEnd);

        // Returns an empty list if required dates or recurrence information are invalid.
        // Also prevents processing when the requested range ends before it begins.
        if (start == null || first == null || last == null ||
                frequency == null || first.after(last)) {

            // Returns the empty list because occurrences cannot be generated.
            return occurrences;
        }

        // Normalizes the frequency before checking supported recurrence types.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        // Checks whether the frequency matches one of the supported recurrence types.
        if (!normalized.equals("DAILY") &&
                !normalized.equals("WEEKLY") &&
                !normalized.equals("MONTHLY")) {

            // Returns the empty list when the frequency is unsupported.
            return occurrences;
        }

        // Stores the optional recurrence end date.
        // Defaults to null for recurring events without an end date.
        Date recurrenceEnd = null;

        // Checks whether a recurrence end date was provided.
        if (endDate != null && !endDate.trim().isEmpty()) {

            // Converts the recurrence end date into a Date object.
            recurrenceEnd = tryParseDate(endDate);

            // Rejects an invalid end date or one before the original event date.
            if (recurrenceEnd == null ||
                    recurrenceEnd.before(start)) {

                // Returns the empty list because the recurrence end date is invalid.
                return occurrences;
            }
        }

        // Generates dates at the latter of the original start date or the beginning of the requested display range.

        // Creates a calendar to track the date currently being evaluated.
        Calendar current = Calendar.getInstance();

        // Starts at whichever date occurs later.
        // Avoids checking dates before the series or requested range begins.
        current.setTime(first.after(start) ? first : start);

        // Removes the time values from the current calendar.
        clearTime(current);

        // Creates a calendar for the last date of the requested display range.
        Calendar lastCalendar = Calendar.getInstance();

        // Sets the calendar to the last requested date.
        lastCalendar.setTime(last);

        // Removes the time values so the comparison uses calendar dates only.
        clearTime(lastCalendar);

        // Stores the optional recurrence end date as a calendar.
        // Remains null if the series does not have an end date.
        Calendar endCalendar = null;

        // Converts the optional recurrence end date for comparison.
        if (recurrenceEnd != null) {

            // Creates a calendar for the recurrence end date.
            endCalendar = Calendar.getInstance();

            // Sets the calendar to the validated recurrence end date.
            endCalendar.setTime(recurrenceEnd);

            // Removes the time values from the recurrence end date.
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

                // Exits the loop because the recurring series has ended.
                break;
            }

            // Converts the current calendar date into the ISO storage format.

            // Retrieves the current calendar date as a Date object.
            Date candidate = current.getTime();

            // Converts the candidate date into yyyy-MM-dd format.
            String candidateIso = isoDate(candidate);

            // Includes the date only if it matches the recurrence pattern and has not been marked as an exception.
            // A null exception list means there are no exception dates to check.
            if (isOccurrence(start, candidate, normalized) &&
                    (exceptions == null ||
                     !exceptions.contains(candidateIso))) {

                // Adds the valid occurrence date to the results.
                occurrences.add(candidateIso);
            }

            // Moves forward one calendar day to check the next possible occurrence.
            // Using calendar days accounts for changes in month and year.
            current.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Returns the generated occurrences in chronological order.
        return occurrences;
    }

    /**
     * Removes the time portion of a Calendar value.
     * @param calendar the Calendar whose time values should be cleared
     */
    private static void clearTime(Calendar calendar) {

        // Resets the time values so date comparisons use calendar days only.

        // Resets the hour to midnight.
        calendar.set(Calendar.HOUR_OF_DAY, 0);

        // Resets the minute to zero.
        calendar.set(Calendar.MINUTE, 0);

        // Resets the second to zero.
        calendar.set(Calendar.SECOND, 0);

        // Resets the millisecond to zero.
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

        // Retrieves the year from the supplied calendar.
        int year = calendar.get(Calendar.YEAR);

        // Retrieves the month from the supplied calendar.
        // Calendar months start at zero for January.
        int month = calendar.get(Calendar.MONTH);

        // Retrieves the day of the month from the supplied calendar.
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // Creates a UTC calendar to avoid daylight saving time differences.
        Calendar utc = Calendar.getInstance(

                // Uses UTC to maintain consistent calendar day calculations.
                TimeZone.getTimeZone("UTC")
        );

        // Resets the UTC calendar before assigning the date components.

        // Clears the existing calendar date and time values.
        utc.clear();

        // Sets the UTC calendar using the original year, month, and day.
        utc.set(year, month, day);

        // Converts milliseconds into a consistent number of calendar days.
        // Divides by 86,400,000, the number of milliseconds in a 24-hour day.
        return utc.getTimeInMillis() / 86400000L;
    }
}