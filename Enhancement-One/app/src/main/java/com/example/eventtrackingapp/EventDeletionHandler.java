package com.example.eventtrackingapp;

// Imports Activity to access the activity displaying the deletion dialogs.
import android.app.Activity;

// Imports AlertDialog to display deletion options and confirmation messages.
import androidx.appcompat.app.AlertDialog;

// Imports Date to work with selected occurrence dates.
import java.util.Date;

// Imports List to store previously skipped occurrence dates.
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

        /**
         * Displays a message related to event deletion.
         * @param message the message to display
         */
        void showMessage(String message);

        /**
         * Notifies the activity when deletion is complete.
         */
        void onDeletionComplete();
    }

    // Stores the activity used to display deletion dialogs.
    private final Activity activity;

    // Provides access to the database for deleting events and occurrences.
    private final DatabaseHelper databaseHelper;

    // Stores the ID of the logged-in user.
    private final int currentUserId;

    // Allows deletion messages and results to be sent back to the activity.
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

        // Stores the activity used to display confirmation dialogs.
        this.activity = activity;

        // Stores the database helper used to access and delete events.
        this.databaseHelper = databaseHelper;

        // Stores the user ID to identify events belonging to the current user.
        this.currentUserId = currentUserId;

        // Stores the callback used to communicate with the activity.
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

        // Checks whether the event has been saved to the database.
        // An event ID of -1 represents a new, unsaved event.
        if (eventId == -1) {

            // Stops deletion because there is no saved event to delete.
            return;
        }

        // Retrieves the recurrence settings associated with the event.
        DatabaseHelper.Recurrence recurrence =
                databaseHelper.getRecurrence(

                        // Identifies the user who owns the event.
                        currentUserId,

                        // Identifies the event being deleted.
                        eventId
                );

        // Uses the appropriate deletion options based on whether the event is recurring or not.
        if (recurrence == null) {

            // Opens the confirmation dialog for deleting a one-time event.
            // Passes false because the event does not have recurrence settings.
            confirmDeleteEntireEvent(eventId, false);

        } else {

            // Displays additional deletion options for recurring events.
            showRecurringDeleteOptions(

                    // Passes the ID of the recurring event.
                    eventId,

                    // Passes the date of the selected occurrence.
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

            // Opens the confirmation dialog for deleting the entire recurring series.
            // Passes true because the event is recurring.
            confirmDeleteEntireEvent(eventId, true);

            // Stops processing because there is no individual occurrence to select.
            return;
        }

        // Creates a dialog to display the available deletion options.
        new AlertDialog.Builder(activity)

                // Sets the title of the deletion options dialog.
                .setTitle("Delete Recurring Event")

                // Asks whether the user wants to delete one occurrence or the entire series.
                .setMessage(
                        "Would you like to delete only the " +
                        "selected occurrence or the entire " +
                        "recurring series?"
                )

                // Adds an option to delete only the selected occurrence.
                .setNeutralButton(
                        "This Occurrence",

                        // Opens the confirmation dialog for deleting an individual occurrence.
                        (dialog, which) ->
                                confirmDeleteOccurrence(

                                        // Passes the ID of the recurring event.
                                        eventId,

                                        // Passes the date of the occurrence to delete.
                                        selectedOccurrenceDate
                                )
                )

                // Adds an option to delete the entire recurring series.
                .setPositiveButton(
                        "Entire Series",

                        // Opens the confirmation dialog for deleting the entire series.
                        (dialog, which) ->
                                confirmDeleteEntireEvent(

                                        // Passes the ID of the recurring event.
                                        eventId,

                                        // Indicates that the event is recurring.
                                        true
                                )
                )

                // Allows the user to cancel without deleting anything.
                .setNegativeButton("Cancel", null)

                // Displays the recurring event deletion options.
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

        // Checks whether the selected occurrence date is missing or empty.
        if (selectedOccurrenceDate == null ||
                selectedOccurrenceDate.trim().isEmpty()) {

            // Notifies the user that the selected occurrence date is unavailable.
            callback.showMessage(
                    "The selected occurrence date could not be found."
            );

            // Stops deletion because the occurrence date is required.
            return;
        }

        // Validates the selected date before attempting to delete the occurrence.
        Date parsedDate =
                RecurrenceCalculator.tryParseDate(
                        selectedOccurrenceDate
                );

        // Checks whether the selected date could be converted into a valid date.
        if (parsedDate == null) {

            // Notifies the user that the selected occurrence date is invalid.
            callback.showMessage(
                    "The selected occurrence date is invalid."
            );

            // Stops deletion when the occurrence date is invalid.
            return;
        }

        // Converts the selected date to yyyy-MM-dd format.
        // Uses the same date format as the stored exception records.
        String occurrenceIso =
                RecurrenceCalculator.isoDate(parsedDate);

        // Retrieves the dates of occurrences that have already been skipped.
        List<String> exceptions =
                databaseHelper.getExceptions(

                        // Identifies the user who owns the recurring event.
                        currentUserId,

                        // Identifies the recurring event whose exceptions are being retrieved.
                        eventId
                );

        // Prevents an occurrence from being deleted more than once.
        if (exceptions.contains(occurrenceIso)) {

            // Notifies the user that the selected occurrence was previously deleted.
            callback.showMessage(
                    "This occurrence has already been deleted."
            );

            // Notifies the activity that no additional deletion is needed.
            callback.onDeletionComplete();

            // Stops processing to prevent a duplicate exception record.
            return;
        }

        // Converts the occurrence date into a format that is easier to read.
        // Uses the formatted date in the confirmation message.
        String readableDate =
                RecurrenceCalculator.displayDate(
                        occurrenceIso
                );

        // Creates a confirmation dialog for deleting the selected occurrence.
        new AlertDialog.Builder(activity)

                // Sets the title of the occurrence deletion dialog.
                .setTitle("Delete This Occurrence?")

                // Displays the selected occurrence date.
                // Explains that the remaining occurrences will not be deleted.
                .setMessage(
                        "Delete the occurrence scheduled for " +
                        readableDate +
                        "?\n\nOther occurrences in this series " +
                        "will remain."
                )

                // Allows the user to cancel without deleting the occurrence.
                .setNegativeButton("Cancel", null)

                // Adds a button to confirm deletion of the selected occurrence.
                .setPositiveButton(
                        "Delete",

                        // Runs the deletion logic after the user confirms.
                        (dialog, which) -> {

                            // Saves an exception to skip the occurrence without deleting the series.
                            boolean deleted =
                                    databaseHelper.addException(

                                            // Identifies the user who owns the recurring event.
                                            currentUserId,

                                            // Identifies the recurring event.
                                            eventId,

                                            // Passes the occurrence date in the database date format.
                                            occurrenceIso
                                    );

                            // Checks whether the exception was successfully saved.
                            if (deleted) {

                                // Notifies the user that the occurrence was deleted.
                                callback.showMessage(
                                        "Occurrence deleted successfully."
                                );

                                // Notifies the activity that deletion is complete.
                                callback.onDeletionComplete();

                            } else {

                                // Notifies the user that the occurrence could not be deleted.
                                callback.showMessage(
                                        "Occurrence could not be deleted."
                                );
                            }
                        }
                )

                // Displays the occurrence deletion confirmation dialog.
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

        // Determines which confirmation message to display.
        // Warns the user that all occurrences will be deleted if the event is recurring.
        String deleteMessage = isRecurring
                ? "This will delete all occurrences of " +
                  "this repeating event. Are you sure?"
                : "Are you sure you want to delete this event?";

        // Creates a confirmation dialog before deleting the event.
        new AlertDialog.Builder(activity)

                // Sets the dialog title based on whether the event is recurring.
                .setTitle(
                        isRecurring
                                ? "Delete Entire Series?"
                                : "Delete Event?"
                )

                // Displays the appropriate deletion confirmation message.
                .setMessage(deleteMessage)

                // Allows the user to cancel without deleting the event.
                .setNegativeButton("Cancel", null)

                // Adds a button to confirm deletion of the event.
                .setPositiveButton(
                        "Delete",

                        // Runs the deletion logic after the user confirms.
                        (dialog, which) -> {

                            // Deletes the event after confirmation.
                            // Related recurrence settings and exceptions are removed by the database.
                            boolean deleted =
                                    databaseHelper.deleteEvent(

                                            // Identifies the user who owns the event.
                                            currentUserId,

                                            // Identifies the event being deleted.
                                            eventId
                                    );

                            // Checks whether the event was successfully deleted.
                            if (deleted) {

                                // Displays a success message based on the type of event deleted.
                                callback.showMessage(
                                        isRecurring
                                                ? "Recurring event series deleted successfully."
                                                : "Event deleted successfully."
                                );

                                // Notifies the activity that deletion is complete.
                                callback.onDeletionComplete();

                            } else {

                                // Notifies the user that the event could not be deleted.
                                callback.showMessage(
                                        "Event could not be deleted."
                                );
                            }
                        }
                )

                // Displays the event deletion confirmation dialog.
                .show();
    }
}