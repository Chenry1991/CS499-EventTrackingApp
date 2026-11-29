package com.example.eventtrackingapp;

import java.util.Calendar;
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
        public final boolean valid;
        public final String errorMessage;

        // Stores the validated event dates.
        public final String startDate;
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
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.startDate = startDate;
            this.endDate = endDate;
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

            return new ValidationResult(
                    true,
                    null,
                    startDate,
                    endDate,
                    reschedulingSeries
            );
        }

        /**
         * Creates a failed validation result with an error message.
         * @param message the reason validation failed
         * @return a failed validation result
         */
        private static ValidationResult failure(String message) {

            return new ValidationResult(
                    false,
                    message,
                    null,
                    null,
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
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);

        // Removes seconds and milliseconds to keep the event time precise to the minute.
        calendar.set(Calendar.SECOND, 0);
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

        if (time == null) {
            return -1;
        }

        try {

            // Separates the stored time into its numeric value and AM/PM indicator.
            String[] parts = time.trim().split("\\s+");

            if (parts.length != 2) {
                return -1;
            }

            // Separates the hour and minute values for validation.
            String[] hourMinute = parts[0].split(":");

            if (hourMinute.length != 2) {
                return -1;
            }

            // Converts the hour and minute strings into integers for validation.
            int hour = Integer.parseInt(hourMinute[0]);
            int minute = Integer.parseInt(hourMinute[1]);

            // Verifies that the hour and minute fall within their valid ranges.
            if (hour < 1 || hour > 12 ||
                    minute < 0 || minute > 59) {
                return -1;
            }

            // Converts the AM/PM indicator to uppercase for consistent comparison.
            String period = parts[1].toUpperCase(
                    java.util.Locale.US
            );

            // Verifies that the time includes a valid AM or PM indicator.
            if (!period.equals("AM") &&
                    !period.equals("PM")) {
                return -1;
            }

            // Converts 12 to 0 so midnight and noon can be handled correctly.
            hour %= 12;

            // Adds 12 hours for PM times to convert them to 24-hour format.
            if (period.equals("PM")) {
                hour += 12;
            }

            // Converts the 24-hour time into minutes after midnight.
            return hour * 60 + minute;

        } catch (NumberFormatException ex) {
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
            return true;
        }

        // Compares the dates in the same format to check whether the start date changed.
        if (!RecurrenceCalculator.isoDate(originalStart)
                .equals(RecurrenceCalculator.isoDate(newStart))) {
            return true;
        }

        // Converts the original and proposed times into minutes after midnight.
        int originalMinutes = parseTime(originalTime);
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
        if (name == null || name.trim().isEmpty() ||
                enteredStartDate == null ||
                enteredStartDate.trim().isEmpty()) {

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
            return ValidationResult.failure(
                    "Please select a valid event date."
            );
        }

        // Verifies that the selected hour and minute are within valid ranges.
        if (hour < 0 || hour > 23 ||
                minute < 0 || minute > 59) {

            return ValidationResult.failure(
                    "Please select a valid event time."
            );
        }

        // Combines the selected date and time for past-date comparisons.
        Calendar proposedDateTime =
                buildDateTime(startDate, hour, minute);

        Calendar now = Calendar.getInstance();

        // Checks whether the start date of an existing recurring series changed.
        boolean recurringStartChanged =
                !isNewEvent &&
                originallyRecurring &&
                startDateChanged(
                        startDate,
                        originalStartDate
                );

        // Checks whether the date or time of an existing one-time event changed.
        boolean oneTimeScheduleChanged =
                !isNewEvent &&
                !originallyRecurring &&
                frequency == null &&
                scheduleChanged(
                        startDate,
                        hour,
                        minute,
                        originalStartDate,
                        originalTime
                );

        // Checks whether the date or time of an existing recurring event changed.
        boolean recurringScheduleChanged =
                !isNewEvent &&
                originallyRecurring &&
                scheduleChanged(
                        startDate,
                        hour,
                        minute,
                        originalStartDate,
                        originalTime
                );

        // Identifies when an existing one-time event is being converted to recurring.
        boolean convertingToRecurring =
                !isNewEvent &&
                !originallyRecurring &&
                frequency != null;

        // Checks whether the schedule changed during the conversion.
        boolean convertedScheduleChanged =
                convertingToRecurring &&
                scheduleChanged(
                        startDate,
                        hour,
                        minute,
                        originalStartDate,
                        originalTime
                );

        // Prevents new events from being scheduled in the past.
        if (isNewEvent &&
                proposedDateTime.before(now)) {

            return ValidationResult.failure(
                    "Event date and time cannot be in the past."
            );
        }

        // Prevents existing one-time events from being moved into the past.
        if (oneTimeScheduleChanged &&
                proposedDateTime.before(now)) {

            return ValidationResult.failure(
                    "An existing event cannot be " +
                    "rescheduled to a past date or time."
            );
        }

        // Prevents existing recurring series from being moved into the past.
        if (recurringScheduleChanged &&
                proposedDateTime.before(now)) {

            return ValidationResult.failure(
                    "A recurring series cannot be " +
                    "rescheduled to a past start date or time."
            );
        }

        // Prevents converted recurring events from being moved into the past.
        if (convertedScheduleChanged &&
                proposedDateTime.before(now)) {

            return ValidationResult.failure(
                    "The recurring event cannot be moved " +
                    "to a past start date or time."
            );
        }

        // Stores the recurrence end date only when one is provided.
        String normalizedEndDate = null;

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
                return ValidationResult.failure(
                        "Please select a valid repeat end date."
                );
            }

            // Verifies that the recurrence end date is not before the start date.
            if (endDate.before(startDate)) {
                return ValidationResult.failure(
                        "Repeat end date cannot be " +
                        "before the event date."
                );
            }

            // Converts the validated end date into ISO format for storage.
            normalizedEndDate =
                    RecurrenceCalculator.isoDate(endDate);
        }

        // Returns the validated dates and whether the recurring series start date changed.
        return ValidationResult.success(
                RecurrenceCalculator.isoDate(startDate),
                normalizedEndDate,
                recurringStartChanged
        );
    }
}