package com.example.eventtrackingapp;

import android.app.Activity;

import androidx.appcompat.app.AlertDialog;

import java.util.Date;
import java.util.List;

/**
 * Handles deleting one-time events, individual recurring occurrences,
 * and entire recurring event series.
 * Keeps event deletion logic separate from AddEditEventActivity.
 */
public class EventDeletionHandler {

    /**
     * Allows the activity to display deletion messages and respond
     * when a deletion is completed.
     */
    public interface DeletionCallback {
        void showMessage(String message);
        void onDeletionComplete();
    }

    private final Activity activity;
    private final DatabaseHelper databaseHelper;
    private final int currentUserId;
    private final DeletionCallback callback;

    /**
     * Initializes the event deletion handler with the activity,
     * database helper, current user, and deletion callback.
     * @param activity the activity used to display confirmation dialogs
     * @param databaseHelper the database helper used to delete events
     * @param currentUserId the ID of the current user
     * @param callback handles deletion messages and completion
     */
    public EventDeletionHandler(
            Activity activity,
            DatabaseHelper databaseHelper,
            int currentUserId,
            DeletionCallback callback) {

        this.activity = activity;
        this.databaseHelper = databaseHelper;
        this.currentUserId = currentUserId;
        this.callback = callback;
    }

    /**
     * Determines whether to delete a one-time event or offer
     * deletion options for a recurring event.
     * @param eventId the ID of the event to delete
     * @param selectedOccurrenceDate the selected occurrence date,
     * or null if no date was selected
     */
    public void deleteEvent(
            int eventId,
            String selectedOccurrenceDate) {

        if (eventId == -1) {
            return;
        }

        DatabaseHelper.Recurrence recurrence =
                databaseHelper.getRecurrence(
                        currentUserId,
                        eventId
                );
        // Uses the appropriate deletion options based on whether the event is recurring or not.
        if (recurrence == null) {
            confirmDeleteEntireEvent(eventId, false);
        } else {
            showRecurringDeleteOptions(
                    eventId,
                    selectedOccurrenceDate
            );
        }
    }

    /**
     * Displays deletion options for a recurring event, allowing the user
     * to delete one occurrence or the entire series.
     * If no occurrence date is selected, opens the confirmation dialog
     * for deleting the entire series.
     * @param eventId the ID of the recurring event
     * @param selectedOccurrenceDate the selected occurrence date,
     * or null if no date was selected
     */
    private void showRecurringDeleteOptions(
            int eventId,
            String selectedOccurrenceDate) {

        // If no specific occurrence was selected, confirm deletion of the entire series.
        if (selectedOccurrenceDate == null ||
                selectedOccurrenceDate.trim().isEmpty()) {

            confirmDeleteEntireEvent(eventId, true);
            return;
        }

        new AlertDialog.Builder(activity)
                .setTitle("Delete Recurring Event")
                .setMessage(
                        "Would you like to delete only the " +
                        "selected occurrence or the entire " +
                        "recurring series?"
                )
                .setNeutralButton(
                        "This Occurrence",
                        (dialog, which) ->
                                confirmDeleteOccurrence(
                                        eventId,
                                        selectedOccurrenceDate
                                )
                )
                .setPositiveButton(
                        "Entire Series",
                        (dialog, which) ->
                                confirmDeleteEntireEvent(
                                        eventId,
                                        true
                                )
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Confirms deletion of a selected recurring occurrence and saves
     * an exception so the remaining occurrences are unaffected.
     * @param eventId the ID of the recurring event
     * @param selectedOccurrenceDate the date of the occurrence to delete
     */
    private void confirmDeleteOccurrence(
            int eventId,
            String selectedOccurrenceDate) {

        if (selectedOccurrenceDate == null ||
                selectedOccurrenceDate.trim().isEmpty()) {

            callback.showMessage(
                    "The selected occurrence date could not be found."
            );
            return;
        }

        // Validates the selected date before attempting to delete the occurrence.
        Date parsedDate =
                RecurrenceCalculator.tryParseDate(
                        selectedOccurrenceDate
                );

        if (parsedDate == null) {
            callback.showMessage(
                    "The selected occurrence date is invalid."
            );
            return;
        }

        String occurrenceIso =
                RecurrenceCalculator.isoDate(parsedDate);

        List<String> exceptions =
                databaseHelper.getExceptions(
                        currentUserId,
                        eventId
                );

        // Prevents an occurrence from being deleted more than once.
        if (exceptions.contains(occurrenceIso)) {
            callback.showMessage(
                    "This occurrence has already been deleted."
            );
            callback.onDeletionComplete();
            return;
        }

        String readableDate =
                RecurrenceCalculator.displayDate(
                        occurrenceIso
                );

        new AlertDialog.Builder(activity)
                .setTitle("Delete This Occurrence?")
                .setMessage(
                        "Delete the occurrence scheduled for " +
                        readableDate +
                        "?\n\nOther occurrences in this series " +
                        "will remain."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Delete",
                        (dialog, which) -> {

                            // Saves an exception to skip the occurrence without deleting the series.
                            boolean deleted =
                                    databaseHelper.addException(
                                            currentUserId,
                                            eventId,
                                            occurrenceIso
                                    );

                            if (deleted) {
                                callback.showMessage(
                                        "Occurrence deleted successfully."
                                );
                                callback.onDeletionComplete();
                            } else {
                                callback.showMessage(
                                        "Occurrence could not be deleted."
                                );
                            }
                        }
                )
                .show();
    }

    /**
     * Displays a confirmation dialog before deleting a one-time event
     * or an entire recurring event series.
     * @param eventId the ID of the event to delete
     * @param isRecurring whether the event is part of a recurring series
     */
    private void confirmDeleteEntireEvent(
            int eventId,
            boolean isRecurring) {

        String deleteMessage = isRecurring
                ? "This will delete all occurrences of " +
                  "this repeating event. Are you sure?"
                : "Are you sure you want to delete this event?";

        new AlertDialog.Builder(activity)
                .setTitle(
                        isRecurring
                                ? "Delete Entire Series?"
                                : "Delete Event?"
                )
                .setMessage(deleteMessage)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Delete",
                        (dialog, which) -> {

                            // Deletes the event after confirmation.
                            boolean deleted =
                                    databaseHelper.deleteEvent(
                                            currentUserId,
                                            eventId
                                    );

                            if (deleted) {
                                callback.showMessage(
                                        isRecurring
                                                ? "Recurring event series deleted successfully."
                                                : "Event deleted successfully."
                                );
                                callback.onDeletionComplete();
                            } else {
                                callback.showMessage(
                                        "Event could not be deleted."
                                );
                            }
                        }
                )
                .show();
    }
}