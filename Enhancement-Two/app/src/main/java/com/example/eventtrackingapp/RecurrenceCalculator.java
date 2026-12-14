package com.example.eventtrackingapp;

// Imports ParsePosition to track how much date text was parsed.
import java.text.ParsePosition;

// Imports SimpleDateFormat to parse and format dates.
import java.text.SimpleDateFormat;

// Imports ArrayList to store generated occurrence dates.
import java.util.ArrayList;

// Imports Calendar to compare dates and move between calendar days.
import java.util.Calendar;

// Imports Date to represent parsed dates.
import java.util.Date;

// Imports List to work with occurrence and exception dates.
import java.util.List;

// Imports Locale to keep formatting and case conversions consistent.
import java.util.Locale;

// Imports TimeZone to support UTC calendar calculations.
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
        
        // Returns the configured strict date formatter.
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
            
            // Returns null because a date is required.
            return null;
        }

        // Removes leading and trailing whitespace from the date text.
        String input = value.trim();

        // Rejects shortened years and unsupported date formats.
        if (!input.matches("\\d{4}-\\d{2}-\\d{2}") &&
                !input.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
            
            // Stops parsing when neither supported date pattern matches.
            return null;
        }

        // Stores the supported date formats in an array.
        String[] patterns = {
                
                // Checks the database date format first.
                "yyyy-MM-dd",
                
                // Also supports the application's original display format.
                "MM/dd/yyyy"
        };

        // Tries each supported date format in order.
        for (String pattern : patterns) {

            // Creates a strict formatter for the current pattern.
            SimpleDateFormat format = formatter(pattern);
            
            // Starts parsing at the beginning of the input string.
            ParsePosition position = new ParsePosition(0);

            // Attempts to parse the input using the current format.
            Date parsed = format.parse(input, position);

            // Verifies that the entire input was parsed successfully.
            if (parsed != null &&
                    position.getIndex() == input.length()) {
                
                // Returns the date when the entire string was parsed successfully.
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
            
            // Throws an error because a missing date cannot be formatted.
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

        // Checks whether the stored date could be parsed.
        if (parsed == null) {
            
            // Returns an empty string for null or preserves the original text otherwise.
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
            
            // Returns false when recurrence information is missing.
            return false;
        }

        // Creates Calendar objects to compare the event dates.
        // Creates a calendar for the original event date.
        Calendar start = Calendar.getInstance();
        
        // Assigns the original event date to the calendar.
        start.setTime(startDate);

        // Creates a calendar for the date being checked.
        Calendar target = Calendar.getInstance();
        
        // Assigns the target date to the calendar.
        target.setTime(targetDate);

        // Removes the time portion so only the calendar dates are compared.
        // Clears the time from the original event date.
        clearTime(start);
        
        // Clears the time from the target date.
        clearTime(target);

        // Prevents an occurrence from taking place before the original event date.
        if (target.before(start)) {
            
            // Rejects dates before the recurring series begins.
            return false;
        }

        // Normalizes the frequency to make comparisons consistent.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        // Checks whether the event repeats every day.
        if ("DAILY".equals(normalized)) {
            
            // Accepts any date on or after the start date for daily recurrence.
            return true;
        }

        // Checks whether the event repeats every week.
        if ("WEEKLY".equals(normalized)) {

            // Converts the original date into a calendar day number.
            long startDay = toEpochDay(start);
            
            // Converts the target date into a calendar day number.
            long targetDay = toEpochDay(target);

            // Checks whether the difference is a multiple of seven days.
            return (targetDay - startDay) % 7 == 0;
        }

        // Checks whether the event repeats every month.
        if ("MONTHLY".equals(normalized)) {

            // Retrieves the original day of the month.
            int startDay = start.get(Calendar.DAY_OF_MONTH);
            
            // Retrieves the target day of the month.
            int targetDay = target.get(Calendar.DAY_OF_MONTH);

            // Accepts matching days of the month without shifting missing dates.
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
        // Uses a list that can grow as matching dates are found.
        List<String> occurrences = new ArrayList<>();

        // Parses the original event date and requested display range.
        // Converts the original event start date.
        Date start = tryParseDate(startDate);
        
        // Converts the beginning of the requested date range.
        Date first = tryParseDate(rangeStart);
        
        // Converts the end of the requested date range.
        Date last = tryParseDate(rangeEnd);

        // Returns an empty list if required dates or recurrence information are invalid.
        if (start == null || first == null || last == null ||
                frequency == null || first.after(last)) {
            
            // Returns the empty list because occurrences cannot be generated.
            return occurrences;
        }

        // Normalizes the frequency before checking supported recurrence types.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        // Checks that the frequency matches a supported recurrence type.
        if (!normalized.equals("DAILY") &&
                !normalized.equals("WEEKLY") &&
                !normalized.equals("MONTHLY")) {
            
            // Returns an empty list for unsupported recurrence types.
            return occurrences;
        }

        // Defaults to no recurrence end date.
        Date recurrenceEnd = null;

        // Checks whether an optional end date was provided.
        if (endDate != null && !endDate.trim().isEmpty()) {

            // Parses the supplied recurrence end date.
            recurrenceEnd = tryParseDate(endDate);

            // Rejects an invalid end date or one before the original event date.
            if (recurrenceEnd == null ||
                    recurrenceEnd.before(start)) {
                
                // Stops generation when the recurrence end date is invalid.
                return occurrences;
            }
        }

        // Generates dates at the latter of the original start date or the beginning of the requested display range.
        // Creates a calendar for the date currently being checked.
        Calendar current = Calendar.getInstance();
        
        // Starts at the later date to avoid checking unnecessary earlier days.
        current.setTime(first.after(start) ? first : start);
        
        // Removes the time portion from the starting calendar.
        clearTime(current);

        // Creates a calendar for the last requested date.
        Calendar lastCalendar = Calendar.getInstance();
        
        // Assigns the end of the display range.
        lastCalendar.setTime(last);
        
        // Removes the time portion for date-only comparisons.
        clearTime(lastCalendar);

        // Defaults to no additional calendar limit for recurrence.
        Calendar endCalendar = null;

        // Converts the optional recurrence end date for comparison.
        if (recurrenceEnd != null) {

            // Creates a calendar for the recurrence end date.
            endCalendar = Calendar.getInstance();
            
            // Assigns the validated recurrence end date.
            endCalendar.setTime(recurrenceEnd);
            
            // Removes the time portion from the end date.
            clearTime(endCalendar);
        }

        /*
         * Generates dates only within the requested display range.
         * This avoids an unlimited series for recurring events
         * that have no end date.
         */
        // Checks each calendar day through the end of the display range.
        while (!current.after(lastCalendar)) {

            // Stops generating occurrences after the recurrence end date.
            if (endCalendar != null &&
                    current.after(endCalendar)) {
                
                // Exits the loop when the recurring series has ended.
                break;
            }

            // Converts the current calendar date into the ISO storage format.
            // Retrieves the date currently being checked.
            Date candidate = current.getTime();
            
            // Formats the candidate date for comparison with saved exceptions.
            String candidateIso = isoDate(candidate);

            // Includes the date only if it matches the recurrence pattern and has not been marked as an exception.
            // Checks the recurrence pattern before searching the exception list.
            if (isOccurrence(start, candidate, normalized) &&
                    
                    // Allows dates when no exception list was provided.
                    (exceptions == null ||
                     
                     // Excludes dates found in the list of skipped occurrences.
                     !exceptions.contains(candidateIso))) {

                // Adds the matching date to the generated occurrence list.
                occurrences.add(candidateIso);
            }

            // Moves forward one calendar day to check the next possible occurrence.
            current.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Returns matching dates in the order they were generated.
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
        
        // Retrieves the month using the calendar's zero-based month value.
        int month = calendar.get(Calendar.MONTH);
        
        // Retrieves the day of the month.
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // Creates a UTC calendar to avoid daylight saving time differences.
        Calendar utc = Calendar.getInstance(
                
                // Uses UTC so daylight saving time does not affect the day calculation.
                TimeZone.getTimeZone("UTC")
        );

        // Resets the UTC calendar before assigning the date components.
        // Clears previously assigned calendar values.
        utc.clear();
        
        // Sets the UTC calendar to the original year, month, and day.
        utc.set(year, month, day);

        // Converts milliseconds into a consistent number of calendar days.
        // Divides by the number of milliseconds in a 24-hour UTC day.
        return utc.getTimeInMillis() / 86400000L;
    }
}