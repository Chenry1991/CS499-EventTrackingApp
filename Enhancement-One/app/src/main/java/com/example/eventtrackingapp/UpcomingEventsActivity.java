package com.example.eventtrackingapp;

// Imports Manifest to access SMS permission names.
import android.Manifest;
// Imports Intent to navigate between screens.
import android.content.Intent;
// Imports SharedPreferences to store user settings.
import android.content.SharedPreferences;
// Imports PackageManager to check permission results.
import android.content.pm.PackageManager;
// Imports ColorStateList to set button colors.
import android.content.res.ColorStateList;
// Imports Cursor to read database records.
import android.database.Cursor;
// Imports Bundle to access saved activity state.
import android.os.Bundle;
// Imports SmsManager to request SMS messages.
import android.telephony.SmsManager;
// Imports Gravity to align screen elements.
import android.view.Gravity;
// Imports View to control visibility.
import android.view.View;
// Imports Button to handle button selections.
import android.widget.Button;
// Imports LinearLayout to arrange event cards.
import android.widget.LinearLayout;
// Imports TextView to display event information.
import android.widget.TextView;
// Imports Toast to display short messages.
import android.widget.Toast;

// Imports EdgeToEdge to support full-screen layouts.
import androidx.activity.EdgeToEdge;
// Imports AppCompatActivity to provide activity functionality.
import androidx.appcompat.app.AppCompatActivity;
// Imports ContextCompat to check permissions.
import androidx.core.content.ContextCompat;
// Imports Insets to access system bar spacing.
import androidx.core.graphics.Insets;
// Imports ViewCompat to handle window insets.
import androidx.core.view.ViewCompat;
// Imports WindowInsetsCompat to identify system bars.
import androidx.core.view.WindowInsetsCompat;

// Imports MaterialButton to create event action buttons.
import com.google.android.material.button.MaterialButton;
// Imports MaterialCardView to create event cards.
import com.google.android.material.card.MaterialCardView;

// Imports ArrayList to store generated events.
import java.util.ArrayList;
// Imports Calendar to work with calendar dates.
import java.util.Calendar;
// Imports Collections to sort event results.
import java.util.Collections;
// Imports Date to represent parsed dates.
import java.util.Date;
// Imports List to work with collections of events.
import java.util.List;

/**
 * Displays the current user's events, including generated recurring occurrences.
 * Provides access to event management through AddEditEventActivity
 * and checks for SMS reminders when the activity is opened or resumed.
 */
public class UpcomingEventsActivity extends AppCompatActivity {

    // Limits the number of upcoming occurrences displayed for each recurring series.
    private static final int OCCURRENCE_LIMIT = 12;

    // Prevents searches for open-ended recurring events from expanding indefinitely.
    private static final int MAX_LOOKAHEAD_MONTHS = 240;

    // Screen elements and database connection used to display events.
    // Stores the layout containing event cards.
    private LinearLayout eventListContainer;
    // Stores the message displayed when no events exist.
    private TextView tvNoEvents;
    // Provides access to saved events.
    private DatabaseHelper databaseHelper;

    // Identifies the currently logged-in user.
    private int currentUserId = -1;

    /**
     * Represents an event occurrence displayed in the event list.
     * Recurring occurrences share the original event ID.
     * Generated occurrences are not stored as separate database records.
     */
    private static class EventOccurrence {

        // Stores the original database event ID.
        int eventId;
        // Stores the event name.
        String name;
        // Stores the occurrence date.
        String date;
        // Stores the scheduled time.
        String time;
        // Stores the recurrence frequency, if any.
        String frequency;
        // Indicates whether the card represents a series without upcoming dates.
        boolean seriesFallback;

        /**
         * Creates an event occurrence for display.
         * @param eventId the original event's database ID
         * @param name the event name
         * @param date the occurrence date
         * @param time the event time
         * @param frequency the recurrence frequency, or null for one-time events
         */
        EventOccurrence(
                int eventId,
                String name,
                String date,
                String time,
                String frequency) {

            // Stores the original event ID.
            this.eventId = eventId;
            // Stores the supplied name.
            this.name = name;
            // Stores the supplied date.
            this.date = date;
            // Stores the supplied time.
            this.time = time;
            // Stores the recurrence frequency.
            this.frequency = frequency;
            // Defaults to a regular occurrence card.
            this.seriesFallback = false;
        }

        /**
         * Creates an event occurrence with an optional series fallback indicator.
         * @param eventId the original event's database ID
         * @param name the event name
         * @param date the event's original start date
         * @param time the event time
         * @param frequency the recurrence frequency
         * @param seriesFallback whether the card represents the entire series
         */
        EventOccurrence(
                int eventId,
                String name,
                String date,
                String time,
                String frequency,
                boolean seriesFallback) {

            // Uses the first constructor to initialize event information.
            this(eventId, name, date, time, frequency);
            // Stores the supplied fallback indicator.
            this.seriesFallback = seriesFallback;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Calls the parent activity initialization method.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and load the upcoming events screen.
        // Enables edge-to-edge display.
        EdgeToEdge.enable(this);
        // Loads the upcoming events layout.
        setContentView(R.layout.activity_upcoming_events);

        // Adjusts screen padding to keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    // Retrieves the space occupied by system bars.
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    // Applies padding using the system bar spacing.
                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    // Returns the window insets after applying padding.
                    return insets;
                }
        );

        // Connects the navigation buttons and event list to the layout.
        // Connects the Add Event button.
        Button btnAddEvent = findViewById(R.id.btnAddEvent);
        // Connects the Logout button.
        Button btnLogout = findViewById(R.id.btnLogout);

        // Connects the layout that holds event cards.
        eventListContainer = findViewById(
                R.id.eventListContainer
        );

        // Connects the empty-list message.
        tvNoEvents = findViewById(R.id.tvNoEvents);

        // Initializes the database connection.
        databaseHelper = new DatabaseHelper(this);

        // Retrieves the account ID saved during login.
        SharedPreferences preferences = getSharedPreferences(
                "AppPreferences",
                MODE_PRIVATE
        );

        // Retrieves the saved user ID or defaults to -1.
        currentUserId = preferences.getInt(
                "CurrentUserId",
                -1
        );

        // Verifies that a valid user is logged in before displaying events.
        if (currentUserId == -1) {

            // Displays an error when user information is missing.
            Toast.makeText(
                    this,
                    "User information could not be found.",
                    Toast.LENGTH_SHORT
            ).show();

            // Closes the activity.
            finish();
            // Stops initialization without a user ID.
            return;
        }

        // Opens the event form when the user chooses to add an event.
        btnAddEvent.setOnClickListener(v -> {

            // Creates an Intent to open the event form.
            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            // Opens the event form.
            startActivity(intent);
        });

        // Clears the saved login information when the user logs out.
        btnLogout.setOnClickListener(v -> {

            // Opens the preferences editor.
            preferences.edit()
                    // Removes the saved username.
                    .remove("CurrentUsername")
                    // Removes the saved user ID.
                    .remove("CurrentUserId")
                    // Applies the preference changes.
                    .apply();

            // Creates an Intent to return to login.
            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    MainActivity.class
            );

            // Clears the navigation stack so the user returns to the login screen.
            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            // Opens the login screen.
            startActivity(intent);
        });
    }

    /**
     * Refreshes the event list and checks for today's SMS reminders
     * whenever the user returns to this activity.
     */
    @Override
    protected void onResume() {
        // Calls the parent resume method.
        super.onResume();

        // Skips database operations if no valid user is logged in.
        if (currentUserId == -1) {
            // Stops refreshing when no user is logged in.
            return;
        }

        // Refreshes the displayed event cards.
        displayEvents();
        // Checks whether reminders need to be sent.
        checkTodaysReminders();
    }

    /**
     * Loads saved events and generates recurring occurrences.
     * Displays at most 12 future occurrences per recurring series,
     * excluding skipped dates. Series with no future occurrences
     * retain a labeled card for editing or deletion.
     * @return the saved events and generated occurrences for display
     */
    private List<EventOccurrence> loadOccurrences() {

        // Creates a list for saved events and generated occurrences.
        List<EventOccurrence> results = new ArrayList<>();

        // Prepares today's date as the beginning of the display range.
        Calendar today = Calendar.getInstance();
        // Removes the current time from today's date.
        clearTime(today);

        // Formats today as the first date in the display range.
        String rangeStartIso =
                RecurrenceCalculator.isoDate(today.getTime());

        // Retrieves only events belonging to the currently logged-in user.
        try (Cursor cursor = databaseHelper.getAllEvents(
                currentUserId)) {

            // Identifies the database columns containing event information.
            // Finds the event ID column.
            int idIndex = cursor.getColumnIndexOrThrow(
                    "Event_ID"
            );

            // Finds the event name column.
            int nameIndex = cursor.getColumnIndexOrThrow(
                    "Event_Name"
            );

            // Finds the event date column.
            int dateIndex = cursor.getColumnIndexOrThrow(
                    "Event_Date"
            );

            // Finds the event time column.
            int timeIndex = cursor.getColumnIndexOrThrow(
                    "Event_Time"
            );

            // Processes each saved event individually.
            while (cursor.moveToNext()) {

                // Reads the original event ID.
                int eventId = cursor.getInt(idIndex);
                // Reads the saved event name.
                String name = cursor.getString(nameIndex);
                // Reads the saved event date.
                String date = cursor.getString(dateIndex);
                // Reads the saved event time.
                String time = cursor.getString(timeIndex);

                // Converts the stored start date before checking recurrence.
                Date parsedStart =
                        RecurrenceCalculator.tryParseDate(date);

                // Checks whether the stored date is invalid.
                if (parsedStart == null) {

                    // Preserves legacy records with invalid dates.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            date,
                            time,
                            null
                    ));

                    // Moves to the next saved event.
                    continue;
                }

                // Converts the valid start date to ISO format.
                String startIso =
                        RecurrenceCalculator.isoDate(parsedStart);

                // Retrieves recurrence information associated with this event.
                DatabaseHelper.Recurrence recurrence =
                        databaseHelper.getRecurrence(
                                currentUserId,
                                eventId
                        );

                // Checks whether the event has recurrence settings.
                if (recurrence == null) {

                    // Preserves existing one-time event behavior.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            startIso,
                            time,
                            null
                    ));

                    // Moves to the next event after adding the one-time event.
                    continue;
                }

                // Retrieves dates that the user has excluded from the series.
                List<String> exceptions =
                        databaseHelper.getExceptions(
                                currentUserId,
                                eventId
                        );

                // Stores the generated dates for the current series.
                List<String> generated;

                // Checks whether the recurring series has an end date.
                if (recurrence.endDate != null &&
                        !recurrence.endDate.trim().isEmpty()) {

                    // Generates valid remaining occurrences through the recurrence end date.
                    generated =
                            RecurrenceCalculator.generateOccurrences(
                                    // Passes the original start date.
                                    startIso,
                                    // Passes the recurrence frequency.
                                    recurrence.frequency,
                                    // Passes the recurrence end date.
                                    recurrence.endDate,
                                    // Starts the display range today.
                                    rangeStartIso,
                                    // Ends the display range on the series end date.
                                    recurrence.endDate,
                                    // Excludes skipped occurrence dates.
                                    exceptions
                            );

                } else {

                    // Generates the next 12 valid occurrences for open-ended series.
                    generated = generateNextOccurrences(
                            // Passes the original start date.
                            startIso,
                            // Passes the recurrence frequency.
                            recurrence.frequency,
                            // Passes the beginning of the search range.
                            rangeStartIso,
                            // Passes the skipped dates.
                            exceptions
                    );
                }

                // Retains access to recurring series that have no upcoming occurrences.
                if (generated.isEmpty()) {
                    // Adds a fallback card so the series can still be managed.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            startIso,
                            time,
                            recurrence.frequency,
                            true
                    ));
                    // Moves to the next saved event.
                    continue;
                }

                // Limits the number of displayed occurrences for each series.
                int displayCount = Math.min(
                        generated.size(), OCCURRENCE_LIMIT);
                // Loops through only the occurrences selected for display.
                for (int i = 0; i < displayCount; i++) {
                    // Retrieves the next generated date.
                    String occurrenceDate = generated.get(i);

                    // Creates a display occurrence using the original event ID.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            occurrenceDate,
                            time,
                            recurrence.frequency
                    ));
                }
            }
        }

        // Sorts all events chronologically before displaying them.
        Collections.sort(results, (first, second) -> {

            // Parses the first occurrence date.
            Date firstDate =
                    RecurrenceCalculator.tryParseDate(first.date);

            // Parses the second occurrence date.
            Date secondDate =
                    RecurrenceCalculator.tryParseDate(second.date);

            // Places records with invalid dates after valid dates.
            if (firstDate == null && secondDate == null) {
                // Treats two invalid dates as equal.
                return 0;
            }

            // Checks whether only the first date is invalid.
            if (firstDate == null) {
                // Places the first record after the second.
                return 1;
            }

            // Checks whether only the second date is invalid.
            if (secondDate == null) {
                // Places the first record before the second.
                return -1;
            }

            // Compares valid dates in chronological order.
            return firstDate.compareTo(secondDate);
        });

        // Returns the sorted event list.
        return results;
    }

    /**
     * Generates up to 12 scheduled occurrences
     * for an event without a recurrence end date.
     * The search window expands when skipped dates
     * leave fewer than 12 valid occurrences.
     * This method does not add database records.
     * @param startIso the original event start date in ISO format
     * @param frequency the recurrence frequency
     * @param rangeStartIso the beginning of the search range
     * @param exceptions the dates excluded from the recurring series
     * @return the next available occurrence dates
     */
    private List<String> generateNextOccurrences(
            String startIso,
            String frequency,
            String rangeStartIso,
            List<String> exceptions) {

        // Creates a list for the generated dates.
        List<String> occurrences = new ArrayList<>();

        // Converts the beginning of the search range for date calculations.
        Date parsedRangeStart =
                RecurrenceCalculator.tryParseDate(
                        rangeStartIso
                );

        // Checks whether the search start date is invalid.
        if (parsedRangeStart == null) {
            // Returns an empty list when the range cannot be used.
            return occurrences;
        }

        // Starts with a twelve-month search window.
        int lookaheadMonths = 12;

        // Repeats the search within the maximum lookahead period.
        while (lookaheadMonths <= MAX_LOOKAHEAD_MONTHS) {

            // Calculates the end of the current search window.
            Calendar rangeEnd = Calendar.getInstance();
            // Starts the calendar at the beginning of the search range.
            rangeEnd.setTime(parsedRangeStart);

            // Extends the range by the current number of months.
            rangeEnd.add(
                    Calendar.MONTH,
                    lookaheadMonths
            );

            // Formats the end of the search window.
            String rangeEndIso =
                    RecurrenceCalculator.isoDate(
                            rangeEnd.getTime()
                    );

            // Generates occurrences within the current search window.
            occurrences =
                    RecurrenceCalculator.generateOccurrences(
                            // Passes the original event date.
                            startIso,
                            // Passes the recurrence frequency.
                            frequency,
                            // Uses null because the series has no end date.
                            null,
                            // Passes the first search date.
                            rangeStartIso,
                            // Passes the last search date.
                            rangeEndIso,
                            // Excludes skipped dates.
                            exceptions
                    );

            // Returns once enough valid occurrences have been found.
            if (occurrences.size() >=
                    OCCURRENCE_LIMIT) {

                // Returns a new list containing only the first twelve dates.
                return new ArrayList<>(
                        occurrences.subList(
                                0,
                                OCCURRENCE_LIMIT
                        )
                );
            }

            // Checks whether the maximum search window has been reached.
            if (lookaheadMonths == MAX_LOOKAHEAD_MONTHS) {
                // Stops expanding the search window.
                break;
            }

            // Doubles the search window without exceeding the maximum.
            lookaheadMonths = Math.min(
                    lookaheadMonths * 2,
                    MAX_LOOKAHEAD_MONTHS
            );
        }

        // Returns the dates found within the allowed search window.
        return occurrences;
    }

    /**
     * Displays saved events and their generated recurring occurrences.
     */
    private void displayEvents() {

        // Clears previously displayed cards before refreshing the list.
        eventListContainer.removeAllViews();

        // Loads the events and recurring occurrences.
        List<EventOccurrence> occurrences =
                loadOccurrences();

        // Displays a message when no events are available.
        if (occurrences.isEmpty()) {

            // Makes the empty-list message visible.
            tvNoEvents.setVisibility(View.VISIBLE);

            // Checks whether the message is already attached to a layout.
            if (tvNoEvents.getParent() == null) {
                // Adds the message to the event list.
                eventListContainer.addView(tvNoEvents);
            }

            // Stops because there are no cards to display.
            return;
        }

        // Hides the empty-list message when events exist.
        tvNoEvents.setVisibility(View.GONE);

        // Creates a card for each saved event or generated occurrence.
        for (EventOccurrence occurrence : occurrences) {
            // Creates a card for the current occurrence.
            addEventCard(occurrence);
        }
    }

    /**
     * Creates an event card using the existing UI design.
     * @param occurrence the event occurrence to display
     */
    private void addEventCard(EventOccurrence occurrence) {

        // Creates a Material card for the event.
        MaterialCardView eventCard =
                new MaterialCardView(this);

        // Defines the card width and height.
        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        // Uses the full available width.
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        // Sets the card height to 64 dp.
                        dpToPx(64)
                );

        // Sets the spacing around the card.
        cardParams.setMargins(
                0,
                dpToPx(8),
                0,
                0
        );

        // Applies the card layout settings.
        eventCard.setLayoutParams(cardParams);
        // Rounds the card corners.
        eventCard.setRadius(dpToPx(16));
        // Adds elevation to the card.
        eventCard.setCardElevation(dpToPx(4));

        // Creates a row to hold event information.
        LinearLayout eventRow = new LinearLayout(this);

        // Arranges the row elements horizontally.
        eventRow.setOrientation(LinearLayout.HORIZONTAL);
        // Centers the row elements vertically.
        eventRow.setGravity(Gravity.CENTER_VERTICAL);

        // Adds padding inside the row.
        eventRow.setPadding(
                dpToPx(12),
                dpToPx(6),
                dpToPx(12),
                dpToPx(6)
        );

        // Displays the event name and recurrence information.
        // Creates the text view for the event name.
        TextView tvEventName = new TextView(this);

        // Starts with the saved event name.
        String displayName = occurrence.name;

        // Checks whether the event has a recurrence frequency.
        if (occurrence.frequency != null) {

            // Adds the readable frequency to the event name.
            displayName += " (" +
                    formatFrequency(occurrence.frequency) +
                    ")";
        }

        // Identifies series cards that have no upcoming occurrences.
        if (occurrence.seriesFallback) {
            // Adds a label explaining that no upcoming dates exist.
            displayName += " - Series (no upcoming dates)";
        }

        // Displays the completed event name.
        tvEventName.setText(displayName);
        // Sets the name text color.
        tvEventName.setTextColor(0xFF212121);
        // Sets the name text size.
        tvEventName.setTextSize(14);

        // Defines the space assigned to the name.
        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        2.0f
                );

        // Applies the name layout settings.
        tvEventName.setLayoutParams(nameParams);

        // Displays the occurrence date in the application's preferred format.
        // Creates the text view for the event date.
        TextView tvEventDate = new TextView(this);

        // Displays the formatted occurrence date.
        tvEventDate.setText(
                RecurrenceCalculator.displayDate(
                        occurrence.date
                )
        );

        // Sets the date text color.
        tvEventDate.setTextColor(0xFF212121);
        // Sets the date text size.
        tvEventDate.setTextSize(13);

        // Defines the space assigned to the date.
        LinearLayout.LayoutParams dateParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.5f
                );

        // Applies the date layout settings.
        tvEventDate.setLayoutParams(dateParams);

        // Displays the scheduled event time.
        // Creates the text view for the event time.
        TextView tvEventTime = new TextView(this);

        // Displays the saved event time.
        tvEventTime.setText(occurrence.time);
        // Sets the time text color.
        tvEventTime.setTextColor(0xFF212121);
        // Sets the time text size.
        tvEventTime.setTextSize(13);

        // Defines the space assigned to the time.
        LinearLayout.LayoutParams timeParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.3f
                );

        // Applies the time layout settings.
        tvEventTime.setLayoutParams(timeParams);

        // Creates the button used to edit or delete the selected event.
        MaterialButton btnEditDelete =
                new MaterialButton(this);

        // Sets the button label from string resources.
        btnEditDelete.setText(R.string.edit_delete);
        // Sets the button text size.
        btnEditDelete.setTextSize(11);
        // Preserves the capitalization of the label.
        btnEditDelete.setAllCaps(false);
        // Keeps the label on one line.
        btnEditDelete.setSingleLine(true);
        // Sets the button text color to white.
        btnEditDelete.setTextColor(0xFFFFFFFF);

        // Sets the button background color.
        btnEditDelete.setBackgroundTintList(
                ColorStateList.valueOf(0xFF6750A4)
        );

        // Rounds the button corners.
        btnEditDelete.setCornerRadius(dpToPx(21));

        // Sets the padding inside the button.
        btnEditDelete.setPadding(
                dpToPx(2),
                0,
                dpToPx(2),
                0
        );

        // Defines the button height and share of the row width.
        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        0,
                        dpToPx(42),
                        1.7f
                );

        // Applies the button layout settings.
        btnEditDelete.setLayoutParams(buttonParams);

        /*
         * Opens the original event and passes its database ID.
         * For recurring events, also pass the selected occurrence date
         * so the form can identify which occurrence the user selected.
         */
        btnEditDelete.setOnClickListener(v -> {

            // Creates an Intent to open the event form.
            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            // Passes the original event ID to the form.
            intent.putExtra(
                    "Event_ID",
                    occurrence.eventId
            );

            // Checks whether the card represents a specific occurrence.
            if (!occurrence.seriesFallback) {
                // Passes the selected occurrence date to the form.
                intent.putExtra(
                        "Occurrence_Date",
                        occurrence.date
                );
            }

            // Opens the selected event.
            startActivity(intent);
        });

        // Adds the event information and action button to the card.
        // Adds the event name to the row.
        eventRow.addView(tvEventName);
        // Adds the event date to the row.
        eventRow.addView(tvEventDate);
        // Adds the event time to the row.
        eventRow.addView(tvEventTime);
        // Adds the edit and delete button to the row.
        eventRow.addView(btnEditDelete);

        // Adds the completed row to the card.
        eventCard.addView(eventRow);
        // Adds the card to the event list.
        eventListContainer.addView(eventCard);
    }

    /**
     * Converts recurrence values to readable labels.
     * @param frequency the stored recurrence frequency
     * @return the formatted recurrence label
     */
    private String formatFrequency(String frequency) {

        // Checks for daily recurrence regardless of capitalization.
        if ("DAILY".equalsIgnoreCase(frequency)) {
            // Returns the readable daily label.
            return "Daily";
        }

        // Checks for weekly recurrence.
        if ("WEEKLY".equalsIgnoreCase(frequency)) {
            // Returns the readable weekly label.
            return "Weekly";
        }

        // Checks for monthly recurrence.
        if ("MONTHLY".equalsIgnoreCase(frequency)) {
            // Returns the readable monthly label.
            return "Monthly";
        }

        // Preserves the original value if it is not a recognized frequency.
        return frequency;
    }

    /**
     * Determines whether an event occurs on today's date.
     * Recurring events respect their end dates
     * and skipped occurrence dates.
     * @param eventDate the original event start date
     * @param recurrence the recurrence information, or null for one-time events
     * @param exceptions the dates excluded from the recurring series
     * @param todayIso today's date in ISO format
     * @return true if the event is scheduled for today
     */
    private boolean occursToday(
            String eventDate,
            DatabaseHelper.Recurrence recurrence,
            List<String> exceptions,
            String todayIso) {

        // Parses the original event date before checking its schedule.
        Date startDate =
                RecurrenceCalculator.tryParseDate(eventDate);

        // Checks whether the original date is invalid.
        if (startDate == null) {
            // Returns false because the schedule cannot be evaluated.
            return false;
        }

        // Converts the original date to ISO format.
        String startIso =
                RecurrenceCalculator.isoDate(startDate);

        // One-time events occur only on their original scheduled date.
        if (recurrence == null) {
            // Checks whether the one-time event is scheduled today.
            return startIso.equals(todayIso);
        }

        // Generates today's occurrence using the series recurrence rules.
        List<String> occurrences =
                RecurrenceCalculator.generateOccurrences(
                        // Passes the original start date.
                        startIso,
                        // Passes the recurrence frequency.
                        recurrence.frequency,
                        // Passes the optional end date.
                        recurrence.endDate,
                        // Starts the requested range today.
                        todayIso,
                        // Ends the requested range today.
                        todayIso,
                        // Excludes skipped dates.
                        exceptions
                );

        // Returns whether today is included in the generated dates.
        return occurrences.contains(todayIso);
    }

    /**
     * Checks today's events for SMS reminders.
     * Recurring events can receive a reminder on
     * each scheduled date, but only once per day.
     */
    private void checkTodaysReminders() {

        // Retrieves the current user's saved notification preferences.
        SharedPreferences preferences =
                getSharedPreferences(
                        "AppPreferences",
                        MODE_PRIVATE
                );

        // Retrieves the SMS preference for the current account.
        boolean smsEnabled = preferences.getBoolean(
                "SmsEnabled_" + currentUserId,
                false
        );

        // Stops if the user has disabled SMS notifications.
        if (!smsEnabled) {
            // Stops checking reminders when SMS is disabled.
            return;
        }

        // Checks whether Android has granted permission to send SMS.
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) != PackageManager.PERMISSION_GRANTED) {
            // Stops when SMS permission is missing.
            return;
        }

        // Retrieves the username associated with the current session.
        String username = preferences.getString(
                "CurrentUsername",
                ""
        );

        // Checks whether the saved username is missing.
        if (username == null || username.isEmpty()) {
            // Stops because the account cannot be identified.
            return;
        }

        // Retrieves the phone number associated with the user's account.
        String phoneNumber =
                databaseHelper.getPhoneNumber(username);

        // Checks whether the account has a phone number.
        if (phoneNumber == null ||
                phoneNumber.isEmpty()) {
            // Stops because there is no recipient number.
            return;
        }

        // Prepares today's date for comparing scheduled occurrences.
        Calendar today = Calendar.getInstance();
        // Removes the current time from today's date.
        clearTime(today);

        // Formats today for comparison with stored dates.
        String todayIso =
                RecurrenceCalculator.isoDate(today.getTime());

        // Checks each event belonging to the current user.
        try (Cursor cursor = databaseHelper.getAllEvents(
                currentUserId)) {

            // Finds the event ID column.
            int idIndex = cursor.getColumnIndexOrThrow(
                    "Event_ID"
            );

            // Finds the event name column.
            int nameIndex = cursor.getColumnIndexOrThrow(
                    "Event_Name"
            );

            // Finds the event date column.
            int dateIndex = cursor.getColumnIndexOrThrow(
                    "Event_Date"
            );

            // Finds the event time column.
            int timeIndex = cursor.getColumnIndexOrThrow(
                    "Event_Time"
            );

            // Processes each saved event.
            while (cursor.moveToNext()) {

                // Reads the event ID.
                int eventId = cursor.getInt(idIndex);
                // Reads the event name.
                String eventName = cursor.getString(nameIndex);
                // Reads the original event date.
                String eventDate = cursor.getString(dateIndex);
                // Reads the scheduled event time.
                String eventTime = cursor.getString(timeIndex);

                // Retrieves recurrence information for the current event.
                DatabaseHelper.Recurrence recurrence =
                        databaseHelper.getRecurrence(
                                currentUserId,
                                eventId
                        );

                // Defaults to no skipped dates.
                List<String> exceptions = null;

                // Retrieves skipped dates when the event is recurring.
                if (recurrence != null) {

                    // Loads the skipped dates for the current series.
                    exceptions = databaseHelper.getExceptions(
                            currentUserId,
                            eventId
                    );
                }

                // Skips events that are not scheduled for today.
                if (!occursToday(
                        eventDate,
                        recurrence,
                        exceptions,
                        todayIso)) {
                    // Moves to the next event when today is not scheduled.
                    continue;
                }

                /*
                 * Creates a unique reminder key using the user ID,
                 * event ID, and current date to prevent duplicate reminders.
                 */
                String reminderKey =
                        "ReminderSent_" +
                        currentUserId + "_" +
                        eventId + "_" +
                        todayIso;

                // Checks whether a reminder request was already recorded today.
                boolean reminderSent =
                        preferences.getBoolean(
                                reminderKey,
                                false
                        );

                // Checks whether the reminder was previously requested.
                if (reminderSent) {
                    // Skips the event to avoid another reminder.
                    continue;
                }

                // Attempts to send the reminder for the scheduled event.
                boolean sent = sendSmsReminder(
                        // Passes the recipient phone number.
                        phoneNumber,
                        // Passes the scheduled event name.
                        eventName,
                        // Passes the scheduled event time.
                        eventTime
                );

                // Checks whether the send request completed without an immediate error.
                if (sent) {

                    // Opens the preferences editor to record the reminder.
                    preferences.edit()
                            .putBoolean(
                                    // Uses the unique reminder key.
                                    reminderKey,
                                    // Records that the reminder was requested.
                                    true
                            )
                            // Applies the preference changes.
                            .apply();
                }
            }
        }
    }

    /**
     * Requests an SMS reminder.
     * Returning true means the send request did not
     * produce an immediate error. It does not confirm
     * that the message was delivered.
     * @param phoneNumber the recipient's phone number
     * @param eventName the name of the scheduled event
     * @param eventTime the scheduled event time
     * @return true if the send request completes without an exception
     */
    private boolean sendSmsReminder(
            String phoneNumber,
            String eventName,
            String eventTime) {

        // Builds the reminder message using the event information.
        String message =
                "Event Tracker Reminder: " +
                eventName +
                " is scheduled for " +
                eventTime +
                " today.";

        try {

// Attempts to request an SMS reminder.

            // Retrieves the Android SMS service.
            SmsManager smsManager =
                    getSystemService(SmsManager.class);

            // Checks whether the SMS service is available.
            if (smsManager == null) {
                // Returns false when the service is unavailable.
                return false;
            }

            // Requests that Android send the reminder message.
            smsManager.sendTextMessage(
                    // Passes the recipient phone number.
                    phoneNumber,
                    // Uses the default SMS service center.
                    null,
                    // Passes the reminder message.
                    message,
                    // Does not request a sent-status callback.
                    null,
                    // Does not request a delivery-status callback.
                    null
            );

            // Returns true when no immediate exception occurred.
            return true;

        // Handles errors raised while requesting the SMS.
        } catch (Exception ex) {

            // Returns false so the reminder is not recorded as sent.
            return false;
        }
    }
    /**
     * Removes the time portion of a Calendar value.
     * This allows date comparisons to use calendar days
     * without being affected by the current time.
     * @param calendar the Calendar whose time values should be cleared
     */
    private void clearTime(Calendar calendar) {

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
     * Converts a density-independent pixel value into screen pixels.
     * @param dp the measurement in density-independent pixels
     * @return the corresponding screen pixel value
     */
    private int dpToPx(int dp) {

        // Multiplies the dp value by the screen density and converts it to an integer.
        return (int) (
                dp *
                getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
    /**
     * Closes the database helper when the activity is destroyed.
     */
    @Override
    protected void onDestroy() {

        // Checks whether the database helper was initialized.
        if (databaseHelper != null) {
            // Closes the database helper to release resources.
            databaseHelper.close();
        }

        // Calls the parent activity cleanup method.
        super.onDestroy();
    }
}