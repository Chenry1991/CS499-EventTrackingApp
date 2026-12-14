package com.example.eventtrackingapp;

// Imports Calendar to combine and compare event dates and times.
import java.util.Calendar;

// Imports Date to store parsed event dates.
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
        
        // Stores the reason validation failed, if applicable.
        public final String errorMessage;

        // Stores the validated event dates.
        // Stores the normalized start date.
        public final String startDate;
        
        // Stores the optional normalized end date.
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
            // Stores the validation status.
            this.valid = valid;
            
            // Stores the validation error message.
            this.errorMessage = errorMessage;
            
            // Stores the validated start date.
            this.startDate = startDate;
            
            // Stores the validated end date.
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

            // Creates a result containing the successfully validated information.
            return new ValidationResult(
                    
                    // Indicates that validation succeeded.
                    true,
                    
                    // Leaves the error message empty because validation succeeded.
                    null,
                    
                    // Passes the normalized start date.
                    startDate,
                    
                    // Passes the optional normalized end date.
                    endDate,
                    
                    // Passes the series rescheduling indicator.
                    reschedulingSeries
            );
        }

        /**
         * Creates a failed validation result with an error message.
         * @param message the reason validation failed
         * @return a failed validation result
         */
        private static ValidationResult failure(String message) {

            // Creates a result containing the validation error.
            return new ValidationResult(
                    
                    // Indicates that validation failed.
                    false,
                    
                    // Passes the reason validation failed.
                    message,
                    
                    // Leaves the validated start date empty.
                    null,
                    
                    // Leaves the validated end date empty.
                    null,
                    
                    // Sets the rescheduling indicator to false.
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
        // Sets the selected hour using 24-hour time.
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        
        // Sets the selected minute.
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
    static int parseTime(String time) {

        // Checks whether a stored time was provided.
        if (time == null) {
            
            // Returns -1 because the time is missing.
            return -1;
        }

        // Attempts to separate and convert the stored time.
        try {

            // Separates the stored time into its numeric value and AM/PM indicator.
            String[] parts = time.trim().split("\\s+");

            // Checks that the time contains two parts.
            if (parts.length != 2) {
                
                // Returns -1 when the expected time format is missing.
                return -1;
            }

            // Separates the hour and minute values for validation.
            String[] hourMinute = parts[0].split(":");

            // Checks that both an hour and minute are present.
            if (hourMinute.length != 2) {
                
                // Returns -1 when the numeric time format is invalid.
                return -1;
            }

            // Converts the hour and minute strings into integers for validation.
            // Converts the hour into an integer.
            int hour = Integer.parseInt(hourMinute[0]);
            
            // Converts the minute into an integer.
            int minute = Integer.parseInt(hourMinute[1]);

            // Verifies that the hour and minute fall within their valid ranges.
            if (hour < 1 || hour > 12 ||
                    minute < 0 || minute > 59) {
                
                // Returns -1 when either value is outside its allowed range.
                return -1;
            }

            // Converts the AM/PM indicator to uppercase for consistent comparison.
            String period = parts[1].toUpperCase(
                    
                    // Uses a consistent locale when converting the period.
                    java.util.Locale.US
            );

            // Verifies that the time includes a valid AM or PM indicator.
            if (!period.equals("AM") &&
                    !period.equals("PM")) {
                
                // Returns -1 when the period is neither AM nor PM.
                return -1;
            }

            // Converts 12 to 0 so midnight and noon can be handled correctly.
            hour %= 12;

            // Adds 12 hours for PM times to convert them to 24-hour format.
            if (period.equals("PM")) {
                
                // Converts the PM hour to its 24-hour equivalent.
                hour += 12;
            }

            // Converts the 24-hour time into minutes after midnight.
            // Returns a numeric time that can be used for sorting and comparisons.
            return hour * 60 + minute;

        // Handles invalid numeric values in the stored time.
        } catch (NumberFormatException ex) {
            
            // Returns -1 when the hour or minute cannot be converted.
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
            
            // Treats an invalid saved date as a schedule change.
            return true;
        }

        // Compares the dates in the same format to check whether the start date changed.
        if (!RecurrenceCalculator.isoDate(originalStart)
                .equals(RecurrenceCalculator.isoDate(newStart))) {
            
            // Returns true because the start dates are different.
            return true;
        }

        // Converts the original and proposed times into minutes after midnight.
        // Converts the saved time into minutes after midnight.
        int originalMinutes = parseTime(originalTime);
        
        // Calculates the proposed time using the same unit.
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
                
                // Compares the normalized dates when the original date is valid.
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

            // Returns an error when required event information is missing.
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
            
            // Returns an error when the selected date is invalid.
            return ValidationResult.failure(
                    "Please select a valid event date."
            );
        }

        // Verifies that the selected hour and minute are within valid ranges.
        if (hour < 0 || hour > 23 ||
                minute < 0 || minute > 59) {

            // Returns an error when the selected time is invalid.
            return ValidationResult.failure(
                    "Please select a valid event time."
            );
        }

        // Combines the selected date and time for past-date comparisons.
        Calendar proposedDateTime =
                buildDateTime(startDate, hour, minute);

        // Retrieves the current date and time for schedule comparisons.
        Calendar now = Calendar.getInstance();

        // Checks whether the start date of an existing recurring series changed.
        boolean recurringStartChanged =
                
                // Checks that the event already exists.
                !isNewEvent &&
                
                // Checks that the event was previously recurring.
                originallyRecurring &&
                
                // Compares the proposed start date with the saved start date.
                startDateChanged(
                        
                        // Passes the proposed start date.
                        startDate,
                        
                        // Passes the original start date.
                        originalStartDate
                );

        // Checks whether the date or time of an existing one-time event changed.
        boolean oneTimeScheduleChanged =
                
                // Checks that the event already exists.
                !isNewEvent &&
                
                // Checks that the event was previously a one-time event.
                !originallyRecurring &&
                
                // Checks that the event is remaining a one-time event.
                frequency == null &&
                
                // Compares the proposed schedule with the saved schedule.
                scheduleChanged(
                        
                        // Passes the proposed start date.
                        startDate,
                        
                        // Passes the proposed hour.
                        hour,
                        
                        // Passes the proposed minute.
                        minute,
                        
                        // Passes the saved start date.
                        originalStartDate,
                        
                        // Passes the saved event time.
                        originalTime
                );

        // Checks whether the date or time of an existing recurring event changed.
        boolean recurringScheduleChanged =
                
                // Checks that the event already exists.
                !isNewEvent &&
                
                // Checks that the event was previously recurring.
                originallyRecurring &&
                
                // Compares the proposed schedule with the saved schedule.
                scheduleChanged(
                        
                        // Passes the proposed start date.
                        startDate,
                        
                        // Passes the proposed hour.
                        hour,
                        
                        // Passes the proposed minute.
                        minute,
                        
                        // Passes the saved start date.
                        originalStartDate,
                        
                        // Passes the saved event time.
                        originalTime
                );

        // Identifies when an existing one-time event is being converted to recurring.
        boolean convertingToRecurring =
                
                // Checks that the event already exists.
                !isNewEvent &&
                
                // Checks that the event was previously non-recurring.
                !originallyRecurring &&
                
                // Checks that a recurrence frequency is now selected.
                frequency != null;

        // Checks whether the schedule changed during the conversion.
        boolean convertedScheduleChanged =
                
                // Checks that the event is being converted to recurring.
                convertingToRecurring &&
                
                // Compares the proposed schedule with the original schedule.
                scheduleChanged(
                        
                        // Passes the proposed start date.
                        startDate,
                        
                        // Passes the proposed hour.
                        hour,
                        
                        // Passes the proposed minute.
                        minute,
                        
                        // Passes the saved start date.
                        originalStartDate,
                        
                        // Passes the saved event time.
                        originalTime
                );

        // Prevents new events from being scheduled in the past.
        if (isNewEvent &&
                proposedDateTime.before(now)) {

            // Returns an error when a new event is scheduled in the past.
            return ValidationResult.failure(
                    "Event date and time cannot be in the past."
            );
        }

        // Prevents existing one-time events from being moved into the past.
        if (oneTimeScheduleChanged &&
                proposedDateTime.before(now)) {

            // Returns an error when a changed one-time schedule is in the past.
            return ValidationResult.failure(
                    "An existing event cannot be " +
                    "rescheduled to a past date or time."
            );
        }

        // Prevents existing recurring series from being moved into the past.
        if (recurringScheduleChanged &&
                proposedDateTime.before(now)) {

            // Returns an error when a changed recurring schedule is in the past.
            return ValidationResult.failure(
                    "A recurring series cannot be " +
                    "rescheduled to a past start date or time."
            );
        }

        // Prevents converted recurring events from being moved into the past.
        if (convertedScheduleChanged &&
                proposedDateTime.before(now)) {

            // Returns an error when a converted event is moved into the past.
            return ValidationResult.failure(
                    "The recurring event cannot be moved " +
                    "to a past start date or time."
            );
        }

        // Stores the recurrence end date only when one is provided.
        String normalizedEndDate = null;

        // Checks whether the event repeats and an end date was entered.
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
                
                // Returns an error when the repeat end date is invalid.
                return ValidationResult.failure(
                        "Please select a valid repeat end date."
                );
            }

            // Verifies that the recurrence end date is not before the start date.
            if (endDate.before(startDate)) {
                
                // Returns an error when the series would end before it starts.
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
                
                // Passes the normalized start date for storage.
                RecurrenceCalculator.isoDate(startDate),
                
                // Passes the normalized end date, if provided.
                normalizedEndDate,
                
                // Passes whether the existing series start date changed.
                recurringStartChanged
        );
    }
}