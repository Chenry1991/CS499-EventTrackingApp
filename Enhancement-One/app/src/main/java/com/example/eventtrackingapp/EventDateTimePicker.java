package com.example.eventtrackingapp;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;

import java.util.Calendar;
import java.util.Date;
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
        void onDateSelected(String date, int year, int month, int day);
    }

    /**
     * Returns the selected time to the caller.
     */
    public interface TimeSelectionCallback {
        void onTimeSelected(String time, int hour, int minute);
    }
    // Holds the activity context used to display the picker dialogs.
    private final Context context;

    /**
     * Initializes the picker with the activity context.
     * @param context the activity context used to display picker dialogs
     */
    public EventDateTimePicker(Context context) {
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
            calendar.setTime(parsedDate);
        }

        // Creates the date picker using the current context and selected date.
        DatePickerDialog dialog = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    // Formats the selected date as MM/dd/yyyy.
                    String selectedDate = String.format(
                            Locale.US,
                            "%02d/%02d/%04d",
                            month + 1,
                            day,
                            year
                    );

                    // Sends the selected date and its calendar values back to the activity.
                    callback.onDateSelected(
                            selectedDate,
                            year,
                            month,
                            day
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        // Restricts new events to dates that are today or later.
        if (isNewEvent) {

            // Gets today's date to use as the minimum selectable date.
            Calendar today = Calendar.getInstance();

            // Resets the time values so the minimum date starts at midnight.
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            // Sets today as the earliest selectable date for new events.
            dialog.getDatePicker().setMinDate(
                    today.getTimeInMillis()
            );
        }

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
                context,
                (view, chosenHour, chosenMinute) -> {

                    // Determines whether the selected time is AM or PM.
                    String period =
                            chosenHour >= 12 ? "PM" : "AM";

                    // Converts the selected hour to 12-hour format for display.
                    int displayHour = chosenHour % 12;

                    // 12-hour time shows 12, not 0, for midnight and noon.
                    if (displayHour == 0) {
                        displayHour = 12;
                    }

                    // Formats the selected time using the 12-hour format with AM or PM.
                    String formattedTime = String.format(
                            Locale.US,
                            "%d:%02d %s",
                            displayHour,
                            chosenMinute,
                            period
                    );

                    // Sends the formatted time and selected hour and minute back to the activity.
                    callback.onTimeSelected(
                            formattedTime,
                            chosenHour,
                            chosenMinute
                    );
                },
                hour,
                minute,
                false
        );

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
            calendar.setTime(existingEnd);
        } else if (startDate != null) {
            calendar.setTime(startDate);
        }

        // Creates the date picker using the current context and selected date.
        DatePickerDialog dialog = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    // Formats the selected end date as MM/dd/yyyy.
                    String selectedDate = String.format(
                            Locale.US,
                            "%02d/%02d/%04d",
                            month + 1,
                            day,
                            year
                    );

                    // Sends the selected end date and its calendar values back to the activity.
                    callback.onDateSelected(
                            selectedDate,
                            year,
                            month,
                            day
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        // Sets the recurring series start date as the earliest selectable end date.
        if (startDate != null) {
            Calendar minimum = Calendar.getInstance();
            minimum.setTime(startDate);

            // Resets the time values so the minimum date starts at midnight.
            minimum.set(Calendar.HOUR_OF_DAY, 0);
            minimum.set(Calendar.MINUTE, 0);
            minimum.set(Calendar.SECOND, 0);
            minimum.set(Calendar.MILLISECOND, 0);

            // Sets the series start date as the earliest selectable end date.
            dialog.getDatePicker().setMinDate(
                    minimum.getTimeInMillis()
            );
        }

        dialog.show();
    }
}