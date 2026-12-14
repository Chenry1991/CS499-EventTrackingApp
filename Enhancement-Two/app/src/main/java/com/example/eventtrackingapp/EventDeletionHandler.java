package com.example.eventtrackingapp;

// Imports Activity to access the screen displaying the deletion dialogs.
import android.app.Activity;

// Imports AlertDialog to display deletion options and confirmation messages.
import androidx.appcompat.app.AlertDialog;

// Imports Date to store and validate occurrence dates.
import java.util.Date;

// Imports List to store previously deleted occurrence dates.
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
         * Displays a message related to the deletion.
         * @param message the message to display
         */
        void showMessage(String message);

        /**
         * Notifies the activity when deletion is completed.
         */
        void onDeletionComplete();
    }

    // Stores the activity used to display deletion dialogs.
    private final Activity activity;

    // Stores the database helper used to access and delete events.
    private final DatabaseHelper databaseHelper;

    // Stores the ID of the currently logged-in user.
    private final int currentUserId;

    // Stores the callback used to communicate with the activity.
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

        // Stores the database helper used for deletion operations.
        this.databaseHelper = databaseHelper;

        // Stores the current user's ID to identify their events.
        this.currentUserId = currentUserId;

        // Stores the callback used to report deletion results.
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
        if (eventId == -1) {

            // Stops deletion because there is no saved event to delete.
            return;
        }

        // Retrieves the recurrence settings for the selected event.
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
            confirmDeleteEntireEvent(eventId, false);

        } else {

            // Displays the available deletion options for a recurring event.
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

            // Opens the confirmation dialog for deleting the entire series.
            confirmDeleteEntireEvent(eventId, true);

            // Stops processing because no individual occurrence was selected.
            return;
        }

        // Creates a dialog containing the recurring event deletion options.
        new AlertDialog.Builder(activity)

                // Sets the title of the deletion dialog.
                .setTitle("Delete Recurring Event")

                // Explains the available deletion options to the user.
                .setMessage(
                        "Would you like to delete only the " +
                        "selected occurrence or the entire " +
                        "recurring series?"
                )

                // Adds an option to delete only the selected occurrence.
                .setNeutralButton(
                        "This Occurrence",

                        // Opens the confirmation dialog for the selected occurrence.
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

                        // Opens the confirmation dialog for the entire series.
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

                // Displays the deletion options dialog.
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

            // Informs the user that the occurrence date could not be found.
            callback.showMessage(
                    "The selected occurrence date could not be found."
            );

            // Stops deletion because an occurrence date is required.
            return;
        }

        // Validates the selected date before attempting to delete the occurrence.
        Date parsedDate =
                RecurrenceCalculator.tryParseDate(
                        selectedOccurrenceDate
                );

        // Checks whether the selected date could be converted into a valid date.
        if (parsedDate == null) {

            // Informs the user that the occurrence date is invalid.
            callback.showMessage(
                    "The selected occurrence date is invalid."
            );

            // Stops deletion because the date is invalid.
            return;
        }

        // Converts the occurrence date to yyyy-MM-dd format.
        // Allows the date to be compared with saved exception dates.
        String occurrenceIso =
                RecurrenceCalculator.isoDate(parsedDate);

        // Retrieves the list of previously skipped occurrences.
        List<String> exceptions =
                databaseHelper.getExceptions(

                        // Identifies the user who owns the event.
                        currentUserId,

                        // Identifies the recurring event.
                        eventId
                );

        // Prevents an occurrence from being deleted more than once.
        if (exceptions.contains(occurrenceIso)) {

            // Informs the user that the occurrence was already deleted.
            callback.showMessage(
                    "This occurrence has already been deleted."
            );

            // Notifies the activity that no further deletion is needed.
            callback.onDeletionComplete();

            // Stops processing to avoid adding a duplicate exception.
            return;
        }

        // Converts the occurrence date into a readable format for the user.
        String readableDate =
                RecurrenceCalculator.displayDate(
                        occurrenceIso
                );

        // Creates a confirmation dialog for deleting one occurrence.
        new AlertDialog.Builder(activity)

                // Sets the title of the confirmation dialog.
                .setTitle("Delete This Occurrence?")

                // Displays the selected date and explains that other occurrences will remain.
                .setMessage(
                        "Delete the occurrence scheduled for " +
                        readableDate +
                        "?\n\nOther occurrences in this series " +
                        "will remain."
                )

                // Allows the user to cancel without deleting the occurrence.
                .setNegativeButton("Cancel", null)

                // Adds a button to confirm deletion of the occurrence.
                .setPositiveButton(
                        "Delete",

                        // Handles the deletion after the user confirms.
                        (dialog, which) -> {

                            // Saves an exception to skip the occurrence without deleting the series.
                            boolean deleted =
                                    databaseHelper.addException(

                                            // Identifies the user who owns the event.
                                            currentUserId,

                                            // Identifies the recurring event.
                                            eventId,

                                            // Passes the formatted date of the occurrence to skip.
                                            occurrenceIso
                                    );

                            // Checks whether the exception was saved successfully.
                            if (deleted) {

                                // Informs the user that the occurrence was deleted.
                                callback.showMessage(
                                        "Occurrence deleted successfully."
                                );

                                // Notifies the activity that deletion is complete.
                                callback.onDeletionComplete();

                            } else {

                                // Informs the user that the occurrence could not be deleted.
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

        // Selects the confirmation message based on the type of event.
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

                // Adds a button to confirm deletion.
                .setPositiveButton(
                        "Delete",

                        // Handles the deletion after the user confirms.
                        (dialog, which) -> {

                            // Deletes the event after confirmation.
                            // Related recurrence settings and exceptions are also removed.
                            boolean deleted =
                                    databaseHelper.deleteEvent(

                                            // Identifies the user who owns the event.
                                            currentUserId,

                                            // Identifies the event to delete.
                                            eventId
                                    );

                            // Checks whether the event was successfully deleted.
                            if (deleted) {

                                // Displays the appropriate success message for the event type.
                                callback.showMessage(
                                        isRecurring
                                                ? "Recurring event series deleted successfully."
                                                : "Event deleted successfully."
                                );

                                // Notifies the activity that deletion is complete.
                                callback.onDeletionComplete();

                            } else {

                                // Informs the user that the event could not be deleted.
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