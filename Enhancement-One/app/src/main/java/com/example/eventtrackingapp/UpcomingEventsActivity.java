package com.example.eventtrackingapp;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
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
    private LinearLayout eventListContainer;
    private TextView tvNoEvents;
    private DatabaseHelper databaseHelper;

    // Identifies the currently logged-in user.
    private int currentUserId = -1;

    /**
     * Represents an event occurrence displayed in the event list.
     * Recurring occurrences share the original event ID.
     * Generated occurrences are not stored as separate database records.
     */
    private static class EventOccurrence {

        int eventId;
        String name;
        String date;
        String time;
        String frequency;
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

            this.eventId = eventId;
            this.name = name;
            this.date = date;
            this.time = time;
            this.frequency = frequency;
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

            this(eventId, name, date, time, frequency);
            this.seriesFallback = seriesFallback;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and load the upcoming events screen.
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_upcoming_events);

        // Adjusts screen padding to keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Connects the navigation buttons and event list to the layout.
        Button btnAddEvent = findViewById(R.id.btnAddEvent);
        Button btnLogout = findViewById(R.id.btnLogout);

        eventListContainer = findViewById(
                R.id.eventListContainer
        );

        tvNoEvents = findViewById(R.id.tvNoEvents);

        // Initializes the database connection.
        databaseHelper = new DatabaseHelper(this);

        // Retrieves the account ID saved during login.
        SharedPreferences preferences = getSharedPreferences(
                "AppPreferences",
                MODE_PRIVATE
        );

        currentUserId = preferences.getInt(
                "CurrentUserId",
                -1
        );

        // Verifies that a valid user is logged in before displaying events.
        if (currentUserId == -1) {

            Toast.makeText(
                    this,
                    "User information could not be found.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Opens the event form when the user chooses to add an event.
        btnAddEvent.setOnClickListener(v -> {

            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            startActivity(intent);
        });

        // Clears the saved login information when the user logs out.
        btnLogout.setOnClickListener(v -> {

            preferences.edit()
                    .remove("CurrentUsername")
                    .remove("CurrentUserId")
                    .apply();

            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    MainActivity.class
            );

            // Clears the navigation stack so the user returns to the login screen.
            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });
    }

    /**
     * Refreshes the event list and checks for today's SMS reminders
     * whenever the user returns to this activity.
     */
    @Override
    protected void onResume() {
        super.onResume();

        // Skips database operations if no valid user is logged in.
        if (currentUserId == -1) {
            return;
        }

        displayEvents();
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

        List<EventOccurrence> results = new ArrayList<>();

        // Prepares today's date as the beginning of the display range.
        Calendar today = Calendar.getInstance();
        clearTime(today);

        String rangeStartIso =
                RecurrenceCalculator.isoDate(today.getTime());

        // Retrieves only events belonging to the currently logged-in user.
        try (Cursor cursor = databaseHelper.getAllEvents(
                currentUserId)) {

            // Identifies the database columns containing event information.
            int idIndex = cursor.getColumnIndexOrThrow(
                    "Event_ID"
            );

            int nameIndex = cursor.getColumnIndexOrThrow(
                    "Event_Name"
            );

            int dateIndex = cursor.getColumnIndexOrThrow(
                    "Event_Date"
            );

            int timeIndex = cursor.getColumnIndexOrThrow(
                    "Event_Time"
            );

            // Processes each saved event individually.
            while (cursor.moveToNext()) {

                int eventId = cursor.getInt(idIndex);
                String name = cursor.getString(nameIndex);
                String date = cursor.getString(dateIndex);
                String time = cursor.getString(timeIndex);

                // Converts the stored start date before checking recurrence.
                Date parsedStart =
                        RecurrenceCalculator.tryParseDate(date);

                if (parsedStart == null) {

                    // Preserves legacy records with invalid dates.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            date,
                            time,
                            null
                    ));

                    continue;
                }

                String startIso =
                        RecurrenceCalculator.isoDate(parsedStart);

                // Retrieves recurrence information associated with this event.
                DatabaseHelper.Recurrence recurrence =
                        databaseHelper.getRecurrence(
                                currentUserId,
                                eventId
                        );

                if (recurrence == null) {

                    // Preserves existing one-time event behavior.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            startIso,
                            time,
                            null
                    ));

                    continue;
                }

                // Retrieves dates that the user has excluded from the series.
                List<String> exceptions =
                        databaseHelper.getExceptions(
                                currentUserId,
                                eventId
                        );

                List<String> generated;

                if (recurrence.endDate != null &&
                        !recurrence.endDate.trim().isEmpty()) {

                    // Generates valid remaining occurrences through the recurrence end date.
                    generated =
                            RecurrenceCalculator.generateOccurrences(
                                    startIso,
                                    recurrence.frequency,
                                    recurrence.endDate,
                                    rangeStartIso,
                                    recurrence.endDate,
                                    exceptions
                            );

                } else {

                    // Generates the next 12 valid occurrences for open-ended series.
                    generated = generateNextOccurrences(
                            startIso,
                            recurrence.frequency,
                            rangeStartIso,
                            exceptions
                    );
                }

                // Retains access to recurring series that have no upcoming occurrences.
                if (generated.isEmpty()) {
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            startIso,
                            time,
                            recurrence.frequency,
                            true
                    ));
                    continue;
                }

                // Limits the number of displayed occurrences for each series.
                int displayCount = Math.min(
                        generated.size(), OCCURRENCE_LIMIT);
                for (int i = 0; i < displayCount; i++) {
                    String occurrenceDate = generated.get(i);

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

            Date firstDate =
                    RecurrenceCalculator.tryParseDate(first.date);

            Date secondDate =
                    RecurrenceCalculator.tryParseDate(second.date);

            // Places records with invalid dates after valid dates.
            if (firstDate == null && secondDate == null) {
                return 0;
            }

            if (firstDate == null) {
                return 1;
            }

            if (secondDate == null) {
                return -1;
            }

            return firstDate.compareTo(secondDate);
        });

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

        List<String> occurrences = new ArrayList<>();

        // Converts the beginning of the search range for date calculations.
        Date parsedRangeStart =
                RecurrenceCalculator.tryParseDate(
                        rangeStartIso
                );

        if (parsedRangeStart == null) {
            return occurrences;
        }

        int lookaheadMonths = 12;

        while (lookaheadMonths <= MAX_LOOKAHEAD_MONTHS) {

            // Calculates the end of the current search window.
            Calendar rangeEnd = Calendar.getInstance();
            rangeEnd.setTime(parsedRangeStart);

            rangeEnd.add(
                    Calendar.MONTH,
                    lookaheadMonths
            );

            String rangeEndIso =
                    RecurrenceCalculator.isoDate(
                            rangeEnd.getTime()
                    );

            // Generates occurrences within the current search window.
            occurrences =
                    RecurrenceCalculator.generateOccurrences(
                            startIso,
                            frequency,
                            null,
                            rangeStartIso,
                            rangeEndIso,
                            exceptions
                    );

            // Returns once enough valid occurrences have been found.
            if (occurrences.size() >=
                    OCCURRENCE_LIMIT) {

                return new ArrayList<>(
                        occurrences.subList(
                                0,
                                OCCURRENCE_LIMIT
                        )
                );
            }

            if (lookaheadMonths == MAX_LOOKAHEAD_MONTHS) {
                break;
            }

            lookaheadMonths = Math.min(
                    lookaheadMonths * 2,
                    MAX_LOOKAHEAD_MONTHS
            );
        }

        return occurrences;
    }

    /**
     * Displays saved events and their generated recurring occurrences.
     */
    private void displayEvents() {

        // Clears previously displayed cards before refreshing the list.
        eventListContainer.removeAllViews();

        List<EventOccurrence> occurrences =
                loadOccurrences();

        // Displays a message when no events are available.
        if (occurrences.isEmpty()) {

            tvNoEvents.setVisibility(View.VISIBLE);

            if (tvNoEvents.getParent() == null) {
                eventListContainer.addView(tvNoEvents);
            }

            return;
        }

        tvNoEvents.setVisibility(View.GONE);

        // Creates a card for each saved event or generated occurrence.
        for (EventOccurrence occurrence : occurrences) {
            addEventCard(occurrence);
        }
    }

    /**
     * Creates an event card using the existing UI design.
     * @param occurrence the event occurrence to display
     */
    private void addEventCard(EventOccurrence occurrence) {

        MaterialCardView eventCard =
                new MaterialCardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dpToPx(64)
                );

        cardParams.setMargins(
                0,
                dpToPx(8),
                0,
                0
        );

        eventCard.setLayoutParams(cardParams);
        eventCard.setRadius(dpToPx(16));
        eventCard.setCardElevation(dpToPx(4));

        LinearLayout eventRow = new LinearLayout(this);

        eventRow.setOrientation(LinearLayout.HORIZONTAL);
        eventRow.setGravity(Gravity.CENTER_VERTICAL);

        eventRow.setPadding(
                dpToPx(12),
                dpToPx(6),
                dpToPx(12),
                dpToPx(6)
        );

        // Displays the event name and recurrence information.
        TextView tvEventName = new TextView(this);

        String displayName = occurrence.name;

        if (occurrence.frequency != null) {

            displayName += " (" +
                    formatFrequency(occurrence.frequency) +
                    ")";
        }

        // Identifies series cards that have no upcoming occurrences.
        if (occurrence.seriesFallback) {
            displayName += " - Series (no upcoming dates)";
        }

        tvEventName.setText(displayName);
        tvEventName.setTextColor(0xFF212121);
        tvEventName.setTextSize(14);

        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        2.0f
                );

        tvEventName.setLayoutParams(nameParams);

        // Displays the occurrence date in the application's preferred format.
        TextView tvEventDate = new TextView(this);

        tvEventDate.setText(
                RecurrenceCalculator.displayDate(
                        occurrence.date
                )
        );

        tvEventDate.setTextColor(0xFF212121);
        tvEventDate.setTextSize(13);

        LinearLayout.LayoutParams dateParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.5f
                );

        tvEventDate.setLayoutParams(dateParams);

        // Displays the scheduled event time.
        TextView tvEventTime = new TextView(this);

        tvEventTime.setText(occurrence.time);
        tvEventTime.setTextColor(0xFF212121);
        tvEventTime.setTextSize(13);

        LinearLayout.LayoutParams timeParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.3f
                );

        tvEventTime.setLayoutParams(timeParams);

        // Creates the button used to edit or delete the selected event.
        MaterialButton btnEditDelete =
                new MaterialButton(this);

        btnEditDelete.setText(R.string.edit_delete);
        btnEditDelete.setTextSize(11);
        btnEditDelete.setAllCaps(false);
        btnEditDelete.setSingleLine(true);
        btnEditDelete.setTextColor(0xFFFFFFFF);

        btnEditDelete.setBackgroundTintList(
                ColorStateList.valueOf(0xFF6750A4)
        );

        btnEditDelete.setCornerRadius(dpToPx(21));

        btnEditDelete.setPadding(
                dpToPx(2),
                0,
                dpToPx(2),
                0
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        0,
                        dpToPx(42),
                        1.7f
                );

        btnEditDelete.setLayoutParams(buttonParams);

        /*
         * Opens the original event and passes its database ID.
         * For recurring events, also pass the selected occurrence date
         * so the form can identify which occurrence the user selected.
         */
        btnEditDelete.setOnClickListener(v -> {

            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            intent.putExtra(
                    "Event_ID",
                    occurrence.eventId
            );

            if (!occurrence.seriesFallback) {
                intent.putExtra(
                        "Occurrence_Date",
                        occurrence.date
                );
            }

            startActivity(intent);
        });

        // Adds the event information and action button to the card.
        eventRow.addView(tvEventName);
        eventRow.addView(tvEventDate);
        eventRow.addView(tvEventTime);
        eventRow.addView(btnEditDelete);

        eventCard.addView(eventRow);
        eventListContainer.addView(eventCard);
    }

    /**
     * Converts recurrence values to readable labels.
     * @param frequency the stored recurrence frequency
     * @return the formatted recurrence label
     */
    private String formatFrequency(String frequency) {

        if ("DAILY".equalsIgnoreCase(frequency)) {
            return "Daily";
        }

        if ("WEEKLY".equalsIgnoreCase(frequency)) {
            return "Weekly";
        }

        if ("MONTHLY".equalsIgnoreCase(frequency)) {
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

        if (startDate == null) {
            return false;
        }

        String startIso =
                RecurrenceCalculator.isoDate(startDate);

        // One-time events occur only on their original scheduled date.
        if (recurrence == null) {
            return startIso.equals(todayIso);
        }

        // Generates today's occurrence using the series recurrence rules.
        List<String> occurrences =
                RecurrenceCalculator.generateOccurrences(
                        startIso,
                        recurrence.frequency,
                        recurrence.endDate,
                        todayIso,
                        todayIso,
                        exceptions
                );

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

        boolean smsEnabled = preferences.getBoolean(
                "SmsEnabled_" + currentUserId,
                false
        );

        // Stops if the user has disabled SMS notifications.
        if (!smsEnabled) {
            return;
        }

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Retrieves the username associated with the current session.
        String username = preferences.getString(
                "CurrentUsername",
                ""
        );

        if (username == null || username.isEmpty()) {
            return;
        }

        // Retrieves the phone number associated with the user's account.
        String phoneNumber =
                databaseHelper.getPhoneNumber(username);

        if (phoneNumber == null ||
                phoneNumber.isEmpty()) {
            return;
        }

        // Prepares today's date for comparing scheduled occurrences.
        Calendar today = Calendar.getInstance();
        clearTime(today);

        String todayIso =
                RecurrenceCalculator.isoDate(today.getTime());

        // Checks each event belonging to the current user.
        try (Cursor cursor = databaseHelper.getAllEvents(
                currentUserId)) {

            int idIndex = cursor.getColumnIndexOrThrow(
                    "Event_ID"
            );

            int nameIndex = cursor.getColumnIndexOrThrow(
                    "Event_Name"
            );

            int dateIndex = cursor.getColumnIndexOrThrow(
                    "Event_Date"
            );

            int timeIndex = cursor.getColumnIndexOrThrow(
                    "Event_Time"
            );

            while (cursor.moveToNext()) {

                int eventId = cursor.getInt(idIndex);
                String eventName = cursor.getString(nameIndex);
                String eventDate = cursor.getString(dateIndex);
                String eventTime = cursor.getString(timeIndex);

                // Retrieves recurrence information for the current event.
                DatabaseHelper.Recurrence recurrence =
                        databaseHelper.getRecurrence(
                                currentUserId,
                                eventId
                        );

                List<String> exceptions = null;

                // Retrieves skipped dates when the event is recurring.
                if (recurrence != null) {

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

                boolean reminderSent =
                        preferences.getBoolean(
                                reminderKey,
                                false
                        );

                if (reminderSent) {
                    continue;
                }

                // Attempts to send the reminder for the scheduled event.
                boolean sent = sendSmsReminder(
                        phoneNumber,
                        eventName,
                        eventTime
                );

                if (sent) {

                    preferences.edit()
                            .putBoolean(
                                    reminderKey,
                                    true
                            )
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

            // Retrieves the Android SMS service.
            SmsManager smsManager =
                    getSystemService(SmsManager.class);

            if (smsManager == null) {
                return false;
            }

            smsManager.sendTextMessage(
                    phoneNumber,
                    null,
                    message,
                    null,
                    null
            );

            return true;

        } catch (Exception ex) {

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

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }
    /**
     * Converts a density-independent pixel value into screen pixels.
     * @param dp the measurement in density-independent pixels
     * @return the corresponding screen pixel value
     */
    private int dpToPx(int dp) {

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

        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}