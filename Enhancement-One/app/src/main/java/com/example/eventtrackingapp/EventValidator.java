package com.example.eventtrackingapp;

// Imports Calendar to compare event dates and times.
import java.util.Calendar;

// Imports Date to work with parsed event dates.
import java.util.Date;

/**
 * Validates event dates, times, and recurrence settings
 * for both one-time and recurring events.
 * Keeps event validation rules separate from
 * Android user-interface logic.
 */
public final class EventValidator {

    // Prevents instances of this utility class from being created.
    private EventValidator() {
    }

    /**
     * Stores the result of event validation, including whether the event
     * is valid, any error message, normalized dates, and whether an
     * existing recurring series has been rescheduled.
     */
    public static final class ValidationResult {

        // Indicates whether validation succeeded and stores any error message.

        // Stores whether the event passed validation.
        public final boolean valid;

        // Stores the reason validation failed, or null if successful.
        public final String errorMessage;

        // Stores the validated event dates.

        // Stores the validated event start date.
        public final String startDate;

        // Stores the validated recurrence end date, if provided.
        public final String endDate;

        // Indicates whether an existing recurring series has a new start date.
        public final boolean reschedulingSeries;

        /**
         * Creates a validation result containing the outcome of validation
         * and the information needed to process the event.
         * @param valid whether the event passed validation
         * @param errorMessage the validation error message, or null if valid
         * @param startDate the normalized event start date
         * @param endDate the normalized recurrence end date, if provided
         * @param reschedulingSeries whether an existing recurring series
         * has a changed start date
         */
        private ValidationResult(
                boolean valid,
                String errorMessage,
                String startDate,
                String endDate,
                boolean reschedulingSeries) {

            // Stores the validation outcome and related event information.

            // Stores whether validation was successful.
            this.valid = valid;

            // Stores any error message returned during validation.
            this.errorMessage = errorMessage;

            // Stores the normalized event start date.
            this.startDate = startDate;

            // Stores the normalized recurrence end date.
            this.endDate = endDate;

            // Stores whether the recurring series start date changed.
            this.reschedulingSeries = reschedulingSeries;
        }

        /**
         * Creates a successful validation result with the normalized dates
         * and information about whether the recurring series was rescheduled.
         * @param startDate the normalized event start date
         * @param endDate the normalized recurrence end date, or null if not provided
         * @param reschedulingSeries whether the recurring series start date changed
         * @return a successful validation result
         */
        private static ValidationResult success(
                String startDate,
                String endDate,
                boolean reschedulingSeries) {

            // Creates a result indicating that the event passed validation.
            return new ValidationResult(

                    // Indicates that validation succeeded.
                    true,

                    // No error message is needed when validation succeeds.
                    null,

                    // Includes the validated event start date.
                    startDate,

                    // Includes the validated recurrence end date.
                    endDate,

                    // Includes whether the recurring series start date changed.
                    reschedulingSeries
            );
        }

        /**
         * Creates a failed validation result with an error message.
         * @param message the reason validation failed
         * @return a failed validation result
         */
        private static ValidationResult failure(String message) {

            // Creates a result indicating that the event failed validation.
            return new ValidationResult(

                    // Indicates that validation failed.
                    false,

                    // Includes the reason validation failed.
                    message,

                    // Does not return a validated start date.
                    null,

                    // Does not return a validated end date.
                    null,

                    // Does not indicate a successful series rescheduling.
                    false
            );
        }
    }

    /**
     * Combines an event date and time into a Calendar object.
     * Sets the seconds and milliseconds to zero so the Calendar
     * represents the selected event date and time.
     * @param date the event date
     * @param hour the selected hour in 24-hour format
     * @param minute the selected minute
     * @return a Calendar containing the event date and time
     */
    private static Calendar buildDateTime(
            Date date,
            int hour,
            int minute) {

        // Creates a Calendar object using the device's current date and time.
        Calendar calendar = Calendar.getInstance();

        // Sets the Calendar to the event's selected date.
        calendar.setTime(date);

        // Sets the event's selected hour and minute using 24-hour time.

        // Sets the hour using the selected hour in 24-hour format.
        calendar.set(Calendar.HOUR_OF_DAY, hour);

        // Sets the minute using the selected minute.
        calendar.set(Calendar.MINUTE, minute);

        // Removes seconds and milliseconds to keep the event time precise to the minute.

        // Resets the seconds to zero.
        calendar.set(Calendar.SECOND, 0);

        // Resets the milliseconds to zero.
        calendar.set(Calendar.MILLISECOND, 0);

        // Returns the Calendar containing the event date and time.
        return calendar;
    }

    /**
     * Converts a stored time in 12-hour format into minutes after midnight.
     * Returns -1 if the time is missing or invalid.
     * @param time the stored event time, such as "2:30 PM"
     * @return the number of minutes after midnight, or -1 if invalid
     */
    private static int parseTime(String time) {

        // Checks whether a stored time was provided.
        if (time == null) {

            // Returns -1 because there is no time to convert.
            return -1;
        }

        // Attempts to convert the stored time into minutes after midnight.
        try {

            // Separates the stored time into its numeric value and AM/PM indicator.
            String[] parts = time.trim().split("\\s+");

            // Checks that the time contains two separate parts.
            if (parts.length != 2) {

                // Returns -1 if the time does not use the expected format.
                return -1;
            }

            // Separates the hour and minute values for validation.
            String[] hourMinute = parts[0].split(":");

            // Checks that both an hour and minute were provided.
            if (hourMinute.length != 2) {

                // Returns -1 if either part of the time is missing.
                return -1;
            }

            // Converts the hour and minute strings into integers for validation.

            // Converts the first value into the selected hour.
            int hour = Integer.parseInt(hourMinute[0]);

            // Converts the second value into the selected minute.
            int minute = Integer.parseInt(hourMinute[1]);

            // Verifies that the hour and minute fall within their valid ranges.
            // Hours must be between 1 and 12, and minutes between 0 and 59.
            if (hour < 1 || hour > 12 ||
                    minute < 0 || minute > 59) {

                // Returns -1 when the hour or minute is invalid.
                return -1;
            }

            // Converts the AM/PM indicator to uppercase for consistent comparison.
            String period = parts[1].toUpperCase(

                    // Uses the U.S. locale for consistent capitalization.
                    java.util.Locale.US
            );

            // Verifies that the time includes a valid AM or PM indicator.
            if (!period.equals("AM") &&
                    !period.equals("PM")) {

                // Returns -1 if the time does not contain AM or PM.
                return -1;
            }

            // Converts 12 to 0 so midnight and noon can be handled correctly.
            hour %= 12;

            // Adds 12 hours for PM times to convert them to 24-hour format.
            if (period.equals("PM")) {

                // Adjusts the hour to its corresponding PM value.
                hour += 12;
            }

            // Converts the 24-hour time into minutes after midnight.
            // Allows event times to be compared using a single numeric value.
            return hour * 60 + minute;

        // Handles cases where the hour or minute cannot be converted into an integer.
        } catch (NumberFormatException ex) {

            // Returns -1 to indicate that the stored time is invalid.
            return -1;
        }
    }

    /**
     * Checks whether an event's start date or time differs from
     * its previously saved schedule.
     * @param newStart the proposed event start date
     * @param newHour the proposed hour in 24-hour format
     * @param newMinute the proposed minute
     * @param originalStartDate the previously saved start date
     * @param originalTime the previously saved event time
     * @return true if the date or time changed, or if the original date is invalid
     */
    private static boolean scheduleChanged(
            Date newStart,
            int newHour,
            int newMinute,
            String originalStartDate,
            String originalTime) {

        // Converts the previously saved start date into a Date object for comparison.
        Date originalStart =
                RecurrenceCalculator.tryParseDate(
                        originalStartDate
                );

        // Returns true if the original date cannot be parsed.
        if (originalStart == null) {

            // Treats an invalid original date as a schedule change.
            return true;
        }

        // Compares the dates in the same format to check whether the start date changed.
        if (!RecurrenceCalculator.isoDate(originalStart)
                .equals(RecurrenceCalculator.isoDate(newStart))) {

            // Returns true because the proposed start date is different.
            return true;
        }

        // Converts the original and proposed times into minutes after midnight.

        // Converts the previously saved event time into minutes.
        int originalMinutes = parseTime(originalTime);

        // Converts the proposed event time into minutes.
        int newMinutes = newHour * 60 + newMinute;

        // Returns true if the original and proposed event times differ.
        return originalMinutes != newMinutes;
    }

    /**
     * Checks whether the start date of an existing recurring series changed.
     * Time changes are not considered by this method.
     * @param newStart the proposed event start date
     * @param originalStartDate the previously saved start date
     * @return true if the original date is invalid or the start date changed
     */
    private static boolean startDateChanged(
            Date newStart,
            String originalStartDate) {

        // Converts the previously saved start date for comparison.
        Date originalStart =
                RecurrenceCalculator.tryParseDate(
                        originalStartDate
                );

        // Treats an invalid original date as a change.
        // Compares both dates in ISO format when the original date is valid.
        return originalStart == null ||
                !RecurrenceCalculator.isoDate(originalStart)
                        .equals(RecurrenceCalculator.isoDate(newStart));
    }

    /**
     * Validates an event and returns normalized dates
     * and information about series rescheduling.
     * @param name the event name
     * @param enteredStartDate the selected event start date
     * @param hour the selected hour in 24-hour format
     * @param minute the selected minute
     * @param frequency the recurrence frequency, or null for a one-time event
     * @param enteredEndDate the optional recurrence end date
     * @param isNewEvent whether this is a new event
     * @param originallyRecurring whether the event was previously recurring
     * @param originalStartDate the previously saved event start date
     * @param originalTime the previously saved event time
     * @return the validation result containing normalized dates or an error
     */
    public static ValidationResult validate(
            String name,
            String enteredStartDate,
            int hour,
            int minute,
            String frequency,
            String enteredEndDate,
            boolean isNewEvent,
            boolean originallyRecurring,
            String originalStartDate,
            String originalTime) {

        // Verifies that the required event information has been provided.
        // Checks for missing or empty event names and start dates.
        if (name == null || name.trim().isEmpty() ||
                enteredStartDate == null ||
                enteredStartDate.trim().isEmpty()) {

            // Returns a failed validation result with a message for the user.
            return ValidationResult.failure(
                    "Please enter the event name, date, and time."
            );
        }

        // Converts the entered start date into a Date object for validation.
        Date startDate =
                RecurrenceCalculator.tryParseDate(
                        enteredStartDate
                );

        // Rejects the date if it cannot be parsed.
        if (startDate == null) {

            // Returns an error message when the selected start date is invalid.
            return ValidationResult.failure(
                    "Please select a valid event date."
            );
        }

        // Verifies that the selected hour and minute are within valid ranges.
        // Hours must be between 0 and 23, and minutes between 0 and 59.
        if (hour < 0 || hour > 23 ||
                minute < 0 || minute > 59) {

            // Returns an error message when the selected time is invalid.
            return ValidationResult.failure(
                    "Please select a valid event time."
            );
        }

        // Combines the selected date and time for past-date comparisons.
        Calendar proposedDateTime =
                buildDateTime(startDate, hour, minute);

        // Retrieves the current date and time for comparison.
        Calendar now = Calendar.getInstance();

        // Checks whether the start date of an existing recurring series changed.
        boolean recurringStartChanged =

                // Ensures the event already exists.
                !isNewEvent &&

                // Ensures the event was previously recurring.
                originallyRecurring &&

                // Compares the proposed and original start dates.
                startDateChanged(
                        startDate,
                        originalStartDate
                );

        // Checks whether the date or time of an existing one-time event changed.
        boolean oneTimeScheduleChanged =

                // Ensures the event already exists.
                !isNewEvent &&

                // Ensures the event was previously a one-time event.
                !originallyRecurring &&

                // Ensures the event is still a one-time event.
                frequency == null &&

                // Compares the proposed schedule with the original schedule.
                scheduleChanged(

                        // Passes the proposed start date.
                        startDate,

                        // Passes the proposed hour.
                        hour,

                        // Passes the proposed minute.
                        minute,

                        // Passes the previously saved start date.
                        originalStartDate,

                        // Passes the previously saved time.
                        originalTime
                );

        // Checks whether the date or time of an existing recurring event changed.
        boolean recurringScheduleChanged =

                // Ensures the event already exists.
                !isNewEvent &&

                // Ensures the event was previously recurring.
                originallyRecurring &&

                // Compares the proposed schedule with the original schedule.
                scheduleChanged(

                        // Passes the proposed start date.
                        startDate,

                        // Passes the proposed hour.
                        hour,

                        // Passes the proposed minute.
                        minute,

                        // Passes the previously saved start date.
                        originalStartDate,

                        // Passes the previously saved time.
                        originalTime
                );

        // Identifies when an existing one-time event is being converted to recurring.
        boolean convertingToRecurring =

                // Ensures the event already exists.
                !isNewEvent &&

                // Ensures the event was not previously recurring.
                !originallyRecurring &&

                // Checks whether a recurrence frequency has been selected.
                frequency != null;

        // Checks whether the schedule changed during the conversion.
        boolean convertedScheduleChanged =

                // Ensures the event is being converted to a recurring event.
                convertingToRecurring &&

                // Compares the proposed schedule with the original schedule.
                scheduleChanged(

                        // Passes the proposed start date.
                        startDate,

                        // Passes the proposed hour.
                        hour,

                        // Passes the proposed minute.
                        minute,

                        // Passes the previously saved start date.
                        originalStartDate,

                        // Passes the previously saved time.
                        originalTime
                );

        // Prevents new events from being scheduled in the past.
        if (isNewEvent &&
                proposedDateTime.before(now)) {

            // Returns an error if the new event is scheduled before the current time.
            return ValidationResult.failure(
                    "Event date and time cannot be in the past."
            );
        }

        // Prevents existing one-time events from being moved into the past.
        // Allows other details to be updated without changing the original schedule.
        if (oneTimeScheduleChanged &&
                proposedDateTime.before(now)) {

            // Returns an error when the proposed schedule is in the past.
            return ValidationResult.failure(
                    "An existing event cannot be " +
                    "rescheduled to a past date or time."
            );
        }

        // Prevents existing recurring series from being moved into the past.
        // Allows existing series with past start dates to retain their original schedule.
        if (recurringScheduleChanged &&
                proposedDateTime.before(now)) {

            // Returns an error when a recurring series is moved to a past date or time.
            return ValidationResult.failure(
                    "A recurring series cannot be " +
                    "rescheduled to a past start date or time."
            );
        }

        // Prevents converted recurring events from being moved into the past.
        if (convertedScheduleChanged &&
                proposedDateTime.before(now)) {

            // Returns an error if the converted event is rescheduled into the past.
            return ValidationResult.failure(
                    "The recurring event cannot be moved " +
                    "to a past start date or time."
            );
        }

        // Stores the recurrence end date only when one is provided.
        // Uses null when the event has no recurrence end date.
        String normalizedEndDate = null;

        // Checks whether the event repeats and an end date was provided.
        if (frequency != null &&
                enteredEndDate != null &&
                !enteredEndDate.trim().isEmpty()) {

            // Converts the entered end date into a Date object for validation.
            Date endDate =
                    RecurrenceCalculator.tryParseDate(
                            enteredEndDate
                    );

            // Rejects the end date if it cannot be parsed.
            if (endDate == null) {

                // Returns an error message when the recurrence end date is invalid.
                return ValidationResult.failure(
                        "Please select a valid repeat end date."
                );
            }

            // Verifies that the recurrence end date is not before the start date.
            if (endDate.before(startDate)) {

                // Returns an error if the recurring series ends before it begins.
                return ValidationResult.failure(
                        "Repeat end date cannot be " +
                        "before the event date."
                );
            }

            // Converts the validated end date into ISO format for storage.
            // Keeps the stored date in yyyy-MM-dd format.
            normalizedEndDate =
                    RecurrenceCalculator.isoDate(endDate);
        }

        // Returns the validated dates and whether the recurring series start date changed.
        return ValidationResult.success(

                // Converts the validated start date into yyyy-MM-dd format.
                RecurrenceCalculator.isoDate(startDate),

                // Returns the normalized end date, or null if none was provided.
                normalizedEndDate,

                // Indicates whether the existing recurring series start date changed.
                recurringStartChanged
        );
    }
}