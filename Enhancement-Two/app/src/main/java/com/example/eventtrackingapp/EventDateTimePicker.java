package com.example.eventtrackingapp;

// Imports DatePickerDialog to allow users to select dates.
import android.app.DatePickerDialog;

// Imports TimePickerDialog to allow users to select times.
import android.app.TimePickerDialog;

// Imports Context to access the activity displaying the dialogs.
import android.content.Context;

// Imports Calendar to manage date and time values.
import java.util.Calendar;

// Imports Date to store and work with dates.
import java.util.Date;

// Imports Locale to maintain consistent date and time formatting.
import java.util.Locale;

/**
 * Manages date and time selection dialogs for the event form.
 * This class separates date/time picker UI behavior from
 * AddEditEventActivity while leaving event validation to
 * EventValidator.
 */
public class EventDateTimePicker {

    /**
     * Returns the selected date to the caller.
     */
    public interface DateSelectionCallback {

        /**
         * Passes the selected date and its individual calendar values.
         * @param date the formatted date
         * @param year the selected year
         * @param month the selected month, starting at 0
         * @param day the selected day of the month
         */
        void onDateSelected(String date, int year, int month, int day);
    }

    /**
     * Returns the selected time to the caller.
     */
    public interface TimeSelectionCallback {

        /**
         * Passes the selected time and its individual time values.
         * @param time the formatted time
         * @param hour the selected hour in 24-hour format
         * @param minute the selected minute
         */
        void onTimeSelected(String time, int hour, int minute);
    }

    // Holds the activity context used to display the picker dialogs.
    private final Context context;

    /**
     * Initializes the picker with the activity context.
     * @param context the activity context used to display picker dialogs
     */
    public EventDateTimePicker(Context context) {

        // Stores the supplied context for use when creating dialogs.
        this.context = context;
    }

    /**
     * Displays the event start-date picker.
     * @param currentDate the date to display when the picker opens
     * @param isNewEvent whether the user is creating a new event
     * @param callback receives the selected date
     */
    public void showEventDatePicker(
            String currentDate,
            boolean isNewEvent,
            DateSelectionCallback callback) {

        // Gets the current date to use as the picker's default date.
        Calendar calendar = Calendar.getInstance();

        // Opens on the event's existing date when it can be parsed.
        Date parsedDate =
                RecurrenceCalculator.tryParseDate(currentDate);

        // Uses the selected date if it was successfully converted.
        if (parsedDate != null) {

            // Updates the calendar to use the existing event date.
            calendar.setTime(parsedDate);
        }

        // Creates the date picker using the current context and selected date.
        DatePickerDialog dialog = new DatePickerDialog(

                // Passes the activity context used to display the dialog.
                context,

                // Handles the date selected by the user.
                (view, year, month, day) -> {

                    // Formats the selected date as MM/dd/yyyy.
                    String selectedDate = String.format(

                            // Uses consistent U.S. date formatting.
                            Locale.US,

                            // Uses two digits for the month and day and four for the year.
                            "%02d/%02d/%04d",

                            // Adds 1 because calendar months start at 0.
                            month + 1,

                            // Passes the selected day of the month.
                            day,

                            // Passes the selected year.
                            year
                    );

                    // Sends the selected date and its calendar values back to the activity.
                    callback.onDateSelected(

                            // Passes the formatted date for display.
                            selectedDate,

                            // Passes the selected year.
                            year,

                            // Passes the original calendar month value.
                            month,

                            // Passes the selected day.
                            day
                    );
                },

                // Sets the year displayed when the picker opens.
                calendar.get(Calendar.YEAR),

                // Sets the month displayed when the picker opens.
                calendar.get(Calendar.MONTH),

                // Sets the day displayed when the picker opens.
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        // Restricts new events to dates that are today or later.
        if (isNewEvent) {

            // Gets today's date to use as the minimum selectable date.
            Calendar today = Calendar.getInstance();

            // Resets the time values so the minimum date starts at midnight.

            // Resets the hour to midnight.
            today.set(Calendar.HOUR_OF_DAY, 0);

            // Resets the minute to zero.
            today.set(Calendar.MINUTE, 0);

            // Resets the second to zero.
            today.set(Calendar.SECOND, 0);

            // Resets the millisecond to zero.
            today.set(Calendar.MILLISECOND, 0);

            // Sets today as the earliest selectable date for new events.
            dialog.getDatePicker().setMinDate(

                    // Converts today's date into milliseconds for the date picker.
                    today.getTimeInMillis()
            );
        }

        // Displays the event date picker to the user.
        dialog.show();
    }

    /**
     * Displays the event time picker.
     * @param selectedHour the currently selected hour, or -1
     * @param selectedMinute the currently selected minute, or -1
     * @param callback receives the selected time
     */
    public void showEventTimePicker(
            int selectedHour,
            int selectedMinute,
            TimeSelectionCallback callback) {

        // Gets the current time to use as the picker's default time.
        Calendar calendar = Calendar.getInstance();

        // Uses the selected hour or the current hour if none was selected.
        int hour = selectedHour >= 0
                ? selectedHour
                : calendar.get(Calendar.HOUR_OF_DAY);

        // Uses the selected minute or the current minute if none was selected.
        int minute = selectedMinute >= 0
                ? selectedMinute
                : calendar.get(Calendar.MINUTE);

        // Creates the time picker using the current context and selected time.
        TimePickerDialog dialog = new TimePickerDialog(

                // Passes the activity context used to display the dialog.
                context,

                // Handles the hour and minute selected by the user.
                (view, chosenHour, chosenMinute) -> {

                    // Determines whether the selected time is AM or PM.
                    String period =
                            chosenHour >= 12 ? "PM" : "AM";

                    // Converts the selected hour to 12-hour format for display.
                    // Uses the remainder after dividing the hour by 12.
                    int displayHour = chosenHour % 12;

                    // 12-hour time shows 12, not 0, for midnight and noon.
                    if (displayHour == 0) {

                        // Replaces zero with 12 for display.
                        displayHour = 12;
                    }

                    // Formats the selected time using the 12-hour format with AM or PM.
                    String formattedTime = String.format(

                            // Uses consistent U.S. time formatting.
                            Locale.US,

                            // Displays the hour, two-digit minute, and AM or PM.
                            "%d:%02d %s",

                            // Passes the converted 12-hour value.
                            displayHour,

                            // Passes the selected minute.
                            chosenMinute,

                            // Passes the AM or PM value.
                            period
                    );

                    // Sends the formatted time and selected hour and minute back to the activity.
                    callback.onTimeSelected(

                            // Passes the formatted time for display.
                            formattedTime,

                            // Passes the original 24-hour value for validation.
                            chosenHour,

                            // Passes the selected minute for validation.
                            chosenMinute
                    );
                },

                // Sets the hour displayed when the picker opens.
                hour,

                // Sets the minute displayed when the picker opens.
                minute,

                // Uses a 12-hour time picker instead of a 24-hour picker.
                false
        );

        // Displays the event time picker to the user.
        dialog.show();
    }

    /**
     * Displays the optional recurring end-date picker.
     * The minimum selectable date is the recurring series start date.
     * @param currentEndDate the existing end date, if any
     * @param seriesStartDate the recurring series start date
     * @param callback receives the selected end date
     */
    public void showRepeatEndDatePicker(
            String currentEndDate,
            String seriesStartDate,
            DateSelectionCallback callback) {

        // Gets the current date to use as the picker's default date.
        Calendar calendar = Calendar.getInstance();

        // Converts the existing end date into a Date object.
        Date existingEnd =
                RecurrenceCalculator.tryParseDate(
                        currentEndDate
                );

        // Converts the recurring series start date into a Date object.
        Date startDate =
                RecurrenceCalculator.tryParseDate(
                        seriesStartDate
                );

        // Uses the existing end date or the series start date as the default.
        if (existingEnd != null) {

            // Opens the picker on the previously selected end date.
            calendar.setTime(existingEnd);

        // Checks whether a valid series start date is available instead.
        } else if (startDate != null) {

            // Opens the picker on the series start date.
            calendar.setTime(startDate);
        }

        // Creates the date picker using the current context and selected date.
        DatePickerDialog dialog = new DatePickerDialog(

                // Passes the activity context used to display the dialog.
                context,

                // Handles the recurrence end date selected by the user.
                (view, year, month, day) -> {

                    // Formats the selected end date as MM/dd/yyyy.
                    String selectedDate = String.format(

                            // Uses consistent U.S. date formatting.
                            Locale.US,

                            // Uses two digits for the month and day and four for the year.
                            "%02d/%02d/%04d",

                            // Adds 1 because calendar months start at 0.
                            month + 1,

                            // Passes the selected day of the month.
                            day,

                            // Passes the selected year.
                            year
                    );

                    // Sends the selected end date and its calendar values back to the activity.
                    callback.onDateSelected(

                            // Passes the formatted end date for display.
                            selectedDate,

                            // Passes the selected year.
                            year,

                            // Passes the original calendar month value.
                            month,

                            // Passes the selected day.
                            day
                    );
                },

                // Sets the year displayed when the picker opens.
                calendar.get(Calendar.YEAR),

                // Sets the month displayed when the picker opens.
                calendar.get(Calendar.MONTH),

                // Sets the day displayed when the picker opens.
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        // Sets the recurring series start date as the earliest selectable end date.
        if (startDate != null) {

            // Creates a calendar to store the minimum selectable date.
            Calendar minimum = Calendar.getInstance();

            // Sets the calendar to the recurring series start date.
            minimum.setTime(startDate);

            // Resets the time values so the minimum date starts at midnight.

            // Resets the hour to midnight.
            minimum.set(Calendar.HOUR_OF_DAY, 0);

            // Resets the minute to zero.
            minimum.set(Calendar.MINUTE, 0);

            // Resets the second to zero.
            minimum.set(Calendar.SECOND, 0);

            // Resets the millisecond to zero.
            minimum.set(Calendar.MILLISECOND, 0);

            // Sets the series start date as the earliest selectable end date.
            dialog.getDatePicker().setMinDate(

                    // Converts the minimum date into milliseconds for the date picker.
                    minimum.getTimeInMillis()
            );
        }

        // Displays the recurrence end-date picker to the user.
        dialog.show();
    }
}