package com.example.eventtrackingapp;

// Imports Android permission names.
import android.Manifest;

// Imports Intent to open other activities.
import android.content.Intent;

// Imports SharedPreferences to access saved user settings.
import android.content.SharedPreferences;

// Imports permission result constants.
import android.content.pm.PackageManager;

// Imports support for button background colors.
import android.content.res.ColorStateList;

// Imports Cursor to read database query results.
import android.database.Cursor;

// Imports the saved activity state.
import android.os.Bundle;

// Imports editable text used by the search listener.
import android.text.Editable;

// Imports the listener used to detect search text changes.
import android.text.TextWatcher;

// Imports the search input field.
import android.widget.EditText;

// Imports the Android SMS service.
import android.telephony.SmsManager;

// Imports alignment options for event cards.
import android.view.Gravity;

// Imports view visibility controls.
import android.view.View;

// Imports standard buttons.
import android.widget.Button;

// Imports the layout used to arrange event cards.
import android.widget.LinearLayout;

// Imports text display elements.
import android.widget.TextView;

// Imports short on-screen messages.
import android.widget.Toast;

// Imports edge-to-edge display support.
import androidx.activity.EdgeToEdge;

// Imports the base activity class.
import androidx.appcompat.app.AppCompatActivity;

// Imports dialogs for filter and sort settings.
import androidx.appcompat.app.AlertDialog;

// Imports grouped radio buttons for selecting options.
import android.widget.RadioGroup;

// Imports support for checking permissions.
import androidx.core.content.ContextCompat;

// Imports system bar spacing information.
import androidx.core.graphics.Insets;

// Imports layout inset support.
import androidx.core.view.ViewCompat;

// Imports system bar inset types.
import androidx.core.view.WindowInsetsCompat;

// Imports the Material Design action button.
import com.google.android.material.button.MaterialButton;

// Imports the Material Design event card.
import com.google.android.material.card.MaterialCardView;

// Imports ArrayList to create working lists of occurrences.
import java.util.ArrayList;

// Imports Calendar for date calculations.
import java.util.Calendar;

// Imports Collections for sorting lists.
import java.util.Collections;

// Imports Date for comparing event dates.
import java.util.Date;

// Imports the List interface for collections of events.
import java.util.List;

// Imports the checkbox used for exact-name searches.
import android.widget.CheckBox;

// Imports HashMap for indexing events by name.
import java.util.HashMap;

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
    // Stores the layout containing the event cards.
    private LinearLayout eventListContainer;
    
    // Stores the message displayed when no events match.
    private TextView tvNoEvents;
    
    // Stores the database connection helper.
    private DatabaseHelper databaseHelper;

    // Provides search, filtering, and sorting for event occurrences.
    private EventSearchService eventSearchService;

    // Stores loaded event occurrences for searching, filtering, and sorting.
    // Keeps loaded occurrences available without repeating database queries for each search.
    private List<EventOccurrence> cachedOccurrences = new ArrayList<>();

    // Stores events by name for efficient exact-match searching.
    // Uses normalized names as keys and lists of matching occurrences as values.
    private HashMap<String, List<EventOccurrence>> nameIndex = new HashMap<>();

    // Searches field used to filter events by name.
    private EditText etSearchEvents;

    // Stores the currently applied event filtering option.
    private String selectedFilter = "All Events";

    // Stores the currently applied event sorting option.
    private String selectedSort = "Date: Earliest First";

    // Checkbox used to enable exact-name searching.
    private CheckBox cbExactMatch;

    // Displays the currently applied filtering and sorting options.
    private TextView tvFilterSortSummary;

    // Identifies the currently logged-in user.
    // Uses -1 until a saved account ID is retrieved.
    private int currentUserId = -1;

    /**
     * Initializes the event screen, search controls,
     * filtering and sorting options, and navigation.
     *
     * @param savedInstanceState the previously saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        
        // Initializes the activity through the parent class.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the upcoming events screen.
        EdgeToEdge.enable(this);
        
        // Loads the event screen layout.
        setContentView(R.layout.activity_upcoming_events);

        // Adjusts screen padding to keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                
                // Retrieves the main screen layout.
                findViewById(R.id.main),
                (v, insets) -> {

                    // Retrieves the space occupied by the system bars.
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    // Applies the system bar spacing as layout padding.
                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    // Returns the insets for further processing.
                    return insets;
                }
        );

        // Connects the navigation buttons and filter settings to the layout.
        // Retrieves the button used to create events.
        Button btnAddEvent = findViewById(R.id.btnAddEvent);
        
        // Retrieves the button used to log out.
        Button btnLogout = findViewById(R.id.btnLogout);

        // Connects the Filter & Sort control to the screen layout.
        LinearLayout btnFilterSort = findViewById(R.id.btnFilterSort);

        // Opens the filtering and sorting settings dialog.
        btnFilterSort.setOnClickListener(v -> showFilterSortDialog());

        // Retrieves the container used to display event cards.
        eventListContainer = findViewById(
                R.id.eventListContainer
        );

        // Retrieves the empty-list message.
        tvNoEvents = findViewById(R.id.tvNoEvents);

        // Connects the search field to the screen layout.
        etSearchEvents = findViewById(R.id.etSearchEvents);

        // Connects the exact-match checkbox to the screen layout.
        cbExactMatch = findViewById(R.id.cbExactMatch);

        // Connects the filter and sort summary to the screen layout.
        tvFilterSortSummary = findViewById(R.id.tvFilterSortSummary);

        // Displays the default filtering and sorting settings.
        tvFilterSortSummary.setText(
                getString(R.string.filter_sort_summary, selectedFilter, selectedSort)
        );

        // Initializes the database connection.
        databaseHelper = new DatabaseHelper(this);

        // Initializes the event search, filtering, and sorting service.
        eventSearchService = new EventSearchService();

        // Refreshes the event list when exact-match searching is enabled or disabled.
        cbExactMatch.setOnCheckedChangeListener((buttonView, isChecked) -> {

            // Checks that a user is logged in before refreshing the list.
            if (currentUserId != -1) {
                
                // Applies the updated exact-match setting.
                displayEvents();
            }
        });

        // Updates the displayed events whenever the search text changes.
        etSearchEvents.addTextChangedListener(new TextWatcher() {

            // No action is needed before the text changes.
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            // No action is needed while the text changes.
            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {

                // Refreshes the event list after the search text is updated.
                // Avoids searching before the user ID is available.
                if (currentUserId != -1) {
                    displayEvents();
                }
            }
        });

        // Retrieves the account ID saved during login.
        // Opens the application's private preferences file.
        SharedPreferences preferences = getSharedPreferences(
                "AppPreferences",
                MODE_PRIVATE
        );

        // Reads the saved account ID or defaults to -1.
        currentUserId = preferences.getInt(
                "CurrentUserId",
                -1
        );

        // Verifies that a valid user is logged in before displaying events.
        if (currentUserId == -1) {

            // Displays an error when account information is missing.
            Toast.makeText(
                    this,
                    "User information could not be found.",
                    Toast.LENGTH_SHORT
            ).show();

            // Closes the screen when no account ID is available.
            finish();
            
            // Stops the remaining initialization.
            return;
        }

        // Opens the event form when the user chooses to add an event.
        btnAddEvent.setOnClickListener(v -> {

            // Creates an intent to open the event form.
            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            // Opens the form for a new event.
            startActivity(intent);
        });

        // Clears the saved login information when the user logs out.
        btnLogout.setOnClickListener(v -> {

            // Opens the preferences editor.
            preferences.edit()
                    
                    // Removes the saved username.
                    .remove("CurrentUsername")
                    
                    // Removes the saved account ID.
                    .remove("CurrentUserId")
                    
                    // Applies the logout changes.
                    .apply();

            // Creates an intent to return to login.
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
        
        // Calls the parent activity when the screen resumes.
        super.onResume();

        // Skips database operations if no valid user is logged in.
        if (currentUserId == -1) {
            
            // Stops the refresh when no user ID is available.
            return;
        }

        // Loads event occurrences once when the screen resumes.
        // Replaces the cached list with the latest database results.
        cachedOccurrences = loadOccurrences();

        // Builds the name index once after loading the events.
        // Rebuilds the index so it reflects the refreshed event list.
        nameIndex = eventSearchService.buildNameIndex(cachedOccurrences);

        // Displays events using the cached list.
        displayEvents();

        // Checks for today's scheduled SMS reminders.
        checkTodaysReminders();

    }

    // Opens the combined filtering and sorting dialog.
    private void showFilterSortDialog() {
        
        // Loads the custom dialog layout.
        View dialogView = getLayoutInflater().inflate(
                R.layout.dialog_filter_sort,
                null
        );

        // Retrieves the filtering options from the dialog.
        RadioGroup filterGroup =
                dialogView.findViewById(R.id.rgEventFilter);

        // Restores the currently applied filtering option.
        if (selectedFilter.equals("Upcoming Events")) {
            
            // Selects the upcoming events radio button.
            filterGroup.check(R.id.rbUpcomingEvents);
        } else if (selectedFilter.equals("One-Time Events")) {
            
            // Selects the one-time events radio button.
            filterGroup.check(R.id.rbOneTimeEvents);
        } else if (selectedFilter.equals("Recurring Events")) {
            
            // Selects the recurring events radio button.
            filterGroup.check(R.id.rbRecurringEvents);
        } else {
            
            // Defaults to displaying all events.
            filterGroup.check(R.id.rbAllEvents);
        }

        // Retrieves the sorting options from the dialog.
        RadioGroup sortGroup =
                dialogView.findViewById(R.id.rgEventSort);

        // Restores the currently applied sorting option.
        if (selectedSort.equals("Date: Latest First")) {
            
            // Restores latest-first date sorting.
            sortGroup.check(R.id.rbDateDescending);
        } else if (selectedSort.equals("Name: A-Z")) {
            
            // Restores alphabetical sorting.
            sortGroup.check(R.id.rbNameAscending);
        } else if (selectedSort.equals("Name: Z-A")) {
           
            // Restores reverse alphabetical sorting.
            sortGroup.check(R.id.rbNameDescending);
        } else {
            
            // Defaults to earliest-first date sorting.
            sortGroup.check(R.id.rbDateAscending);
        }

        // Creates the filter and sort dialog.
        new AlertDialog.Builder(this)
                
                // Sets the dialog title from string resources.
                .setTitle(R.string.filter_sort)
                
                // Attaches the custom layout.
                .setView(dialogView)
                
                // Applies changes only when the Apply button is selected.
                .setPositiveButton(R.string.apply, (dialog, which) -> {

                    // Retrieves the selected filtering option.
                    int filterId = filterGroup.getCheckedRadioButtonId();

                    if (filterId == R.id.rbAllEvents) {
                        
                        // Stores the all-events filter.
                        selectedFilter = "All Events";
                    } else if (filterId == R.id.rbUpcomingEvents) {
                        
                        // Stores the upcoming-events filter.
                        selectedFilter = "Upcoming Events";
                    } else if (filterId == R.id.rbOneTimeEvents) {
                        
                        // Stores the one-time filter.
                        selectedFilter = "One-Time Events";
                    } else if (filterId == R.id.rbRecurringEvents) {
                        
                        // Stores the recurring-events filter.
                        selectedFilter = "Recurring Events";
                    }

                    // Retrieves the selected sorting option.
                    int sortId = sortGroup.getCheckedRadioButtonId();

                    if (sortId == R.id.rbDateAscending) {
                        
                        // Stores ascending date sorting.
                        selectedSort = "Date: Earliest First";
                    } else if (sortId == R.id.rbDateDescending) {
                        
                        // Stores descending date sorting.
                        selectedSort = "Date: Latest First";
                    } else if (sortId == R.id.rbNameAscending) {
                        
                        // Stores ascending name sorting.
                        selectedSort = "Name: A-Z";
                    } else if (sortId == R.id.rbNameDescending) {
                        
                        // Stores descending name sorting.
                        selectedSort = "Name: Z-A";
                    }

                    // Updates the summary to show the applied filter and sort settings.
                    tvFilterSortSummary.setText(
                            getString(R.string.filter_sort_summary, selectedFilter, selectedSort)
                    );

                    // Refreshes the event list using the applied filter and sort settings.
                    displayEvents();
                })
                
                // Closes the dialog without applying changes when canceled.
                .setNegativeButton(R.string.cancel, null)
                
                // Displays the completed dialog.
                .show();
    }

    /**
     * Loads saved events and generates recurring occurrences.
     * Displays at most 12 future occurrences per recurring series,
     * excluding skipped dates. Series with no future occurrences
     * retain a labeled card for editing or deletion.
     *
     * @return the saved events and generated occurrences for display
     */
    private List<EventOccurrence> loadOccurrences() {

        // Creates a list to hold saved events and generated occurrences.
        List<EventOccurrence> results = new ArrayList<>();

        // Prepares today's date as the beginning of the display range.
        Calendar today = Calendar.getInstance();
        
        // Resets today's time to midnight.
        clearTime(today);

        // Formats today's date for recurrence calculations.
        String rangeStartIso =
                RecurrenceCalculator.isoDate(today.getTime());

        // Retrieves only events belonging to the currently logged-in user.
        // Automatically closes the database cursor when processing finishes.
        try (Cursor cursor = databaseHelper.getAllEvents(
                currentUserId)) {

            // Identifies the database columns containing event information.
            // Retrieves the position of the event ID column.
            int idIndex = cursor.getColumnIndexOrThrow(
                    "Event_ID"
            );

            // Retrieves the position of the event name column.
            int nameIndex = cursor.getColumnIndexOrThrow(
                    "Event_Name"
            );

            // Retrieves the position of the event date column.
            int dateIndex = cursor.getColumnIndexOrThrow(
                    "Event_Date"
            );

            // Retrieves the position of the event time column.
            int timeIndex = cursor.getColumnIndexOrThrow(
                    "Event_Time"
            );

            // Processes each saved event individually.
            while (cursor.moveToNext()) {

                // Reads the original database ID.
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

                // Checks whether the stored date could be parsed.
                if (parsedStart == null) {

                    // Preserves legacy records with invalid dates.
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            date,
                            time,
                            null
                    ));

                    // Moves to the next record without generating occurrences.
                    continue;
                }

                // Normalizes the valid start date for consistent comparisons.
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

                    // Moves to the next record after adding the one-time event.
                    continue;
                }

                // Retrieves dates that the user has excluded from the series.
                List<String> exceptions =
                        databaseHelper.getExceptions(
                                currentUserId,
                                eventId
                        );

                // Declares the list used to hold generated dates.
                List<String> generated;

                // Generates upcoming occurrences using a limited search window.
                // The recurrence end date is still enforced by the calculator.
                generated = generateNextOccurrences(
                        
                        // Passes the original start date.
                        startIso,
                        
                        // Passes the recurrence frequency.
                        recurrence.frequency,
                        
                        // Passes today's date as the beginning of the search.
                        rangeStartIso,
                        
                        // Passes the optional recurrence end date.
                        recurrence.endDate,
                        
                        // Passes the skipped occurrence dates.
                        exceptions
                );

                // Retains access to recurring series that have no upcoming occurrences.
                // Checks whether the series has any available upcoming dates.
                if (generated.isEmpty()) {
                    results.add(new EventOccurrence(
                            eventId,
                            name,
                            startIso,
                            time,
                            
                            // Retains the frequency for the series card.
                            recurrence.frequency,
                            
                            // Marks the card as a series fallback.
                            true
                    ));
                    
                    // Moves to the next saved event.
                    continue;
                }

                // Limits the number of displayed occurrences for each series.
                int displayCount = Math.min(
                        generated.size(), OCCURRENCE_LIMIT);
                
                // Iterates only through the number of dates allowed for display.
                for (int i = 0; i < displayCount; i++) {
                   
                    // Retrieves the generated date at the current list position.
                    String occurrenceDate = generated.get(i);

                    // Creates a display object without inserting a database record.
                    results.add(new EventOccurrence(
                            
                            // Shares the original event ID across generated occurrences.
                            eventId,
                            name,
                            
                            // Uses the generated date rather than the original start date.
                            occurrenceDate,
                            time,
                            recurrence.frequency
                    ));
                }
            }
        }

        // Sorts all events chronologically before displaying them.
        // Uses a comparator to establish chronological order.
        Collections.sort(results, (first, second) -> {

            // Parses the first occurrence date for comparison.
            Date firstDate =
                    RecurrenceCalculator.tryParseDate(first.getDate());

            // Parses the second occurrence date for comparison.
            Date secondDate =
                    RecurrenceCalculator.tryParseDate(second.getDate());

            // Places records with invalid dates after valid dates.
            if (firstDate == null && secondDate == null) {
                
                // Treats two invalid dates as equal for sorting.
                return 0;
            }

            if (firstDate == null) {
                
                // Places the first occurrence after the second.
                return 1;
            }

            if (secondDate == null) {
                
                // Places the second occurrence after the first.
                return -1;
            }

            // Compares valid dates in ascending order.
            return firstDate.compareTo(secondDate);
        });

        // Returns the completed list for caching.
        return results;
    }

    /**
     * Generates up to 12 upcoming scheduled occurrences for a recurring event.
     * Supports recurring events with or without an end date.
     * Expands the search window when skipped dates leave fewer than
     * 12 valid occurrences, up to the maximum lookahead period.
     * This method does not add database records.
     *
     * @param startIso      the original event start date in ISO format
     * @param frequency     the recurrence frequency
     * @param rangeStartIso the beginning of the search range
     * @param endDate       the optional recurrence end date
     * @param exceptions    the dates excluded from the recurring series
     * @return the next available occurrence dates
     */
    private List<String> generateNextOccurrences(
            String startIso,
            String frequency,
            String rangeStartIso,
            String endDate,
            List<String> exceptions) {

        // Creates an empty list for generated dates.
        List<String> occurrences = new ArrayList<>();

        // Converts the beginning of the search range for date calculations.
        Date parsedRangeStart =
                RecurrenceCalculator.tryParseDate(
                        rangeStartIso
                );

        // Checks whether the search start date is valid.
        if (parsedRangeStart == null) {
            
            // Returns no occurrences when the range cannot be parsed.
            return occurrences;
        }

        // Starts with a twelve-month search window.
        int lookaheadMonths = 12;

        // Repeats the search until enough dates are found or the limit is reached.
        while (true) {

            // Calculates the end of the current search window.
            Calendar rangeEnd = Calendar.getInstance();
            
            // Starts each search window from the same date.
            rangeEnd.setTime(parsedRangeStart);

            // Extends the range by the current number of months.
            rangeEnd.add(
                    Calendar.MONTH,
                    lookaheadMonths
            );

            // Converts the search end date to ISO format.
            String rangeEndIso =
                    RecurrenceCalculator.isoDate(
                            rangeEnd.getTime()
                    );

            // Generates occurrences within the current search window.
            // Replaces the previous results with dates from the expanded window.
            occurrences =
                    RecurrenceCalculator.generateOccurrences(
                            startIso,
                            frequency,
                            endDate,
                            rangeStartIso,
                            rangeEndIso,
                            exceptions
                    );

            // Returns once enough valid occurrences have been found.
            // Checks whether enough occurrences are available for display.
            if (occurrences.size() >=
                    OCCURRENCE_LIMIT) {

                // Copies only the first twelve dates into a separate list.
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

        // Returns the available dates when fewer than twelve are found.
        return occurrences;
    }

    /**
     * Displays saved events and their generated recurring occurrences.
     */
    private void displayEvents() {

        // Clears previously displayed cards before refreshing the list.
        eventListContainer.removeAllViews();

        // Creates a working copy of the cached events.
        // Keeps search and sort operations separate from the cached list.
        List<EventOccurrence> occurrences =
                new ArrayList<>(cachedOccurrences);

        // Retrieves the search text entered by the user.
        String searchText = etSearchEvents.getText().toString();

        // Determines whether to use exact-name or substring searching.
        // Uses the index only when exact matching is selected and text is present.
        if (cbExactMatch.isChecked() && !searchText.trim().isEmpty()) {

            // Retrieves matching events from the cached HashMap.
            // Looks up the normalized name instead of scanning every occurrence.
            occurrences = eventSearchService.findByExactName(
                    nameIndex,
                    searchText
            );

        } else {

            // Uses a linear search to find event names containing the search text.
            // Checks the working list for partial-name matches.
            occurrences = eventSearchService.searchByName(
                    occurrences,
                    searchText
            );
        }

        // Filters events based on the selected category.
        // Checks whether the upcoming filter is selected.
        if (selectedFilter.equals("Upcoming Events")) {

            // Displays only events scheduled for today or later.
            occurrences = eventSearchService.filterUpcoming(occurrences);

        // Checks whether the one-time filter is selected.
        } else if (selectedFilter.equals("One-Time Events")) {

            // Displays only events that do not have a recurrence frequency.
            occurrences = eventSearchService.filterOneTime(occurrences);

        // Checks whether the recurring filter is selected.
        } else if (selectedFilter.equals("Recurring Events")) {

            // Displays only events that have a recurrence frequency.
            occurrences = eventSearchService.filterRecurring(occurrences);
        }

        // Sorts the filtered events using the selected Comparator.
        // Checks whether earliest-first sorting is selected.
        if (selectedSort.equals("Date: Earliest First")) {

            // Sorts events by date in ascending order.
            occurrences = eventSearchService.sortByDateAscending(occurrences);

        // Checks whether latest-first sorting is selected.
        } else if (selectedSort.equals("Date: Latest First")) {

            // Sorts events by date in descending order.
            occurrences = eventSearchService.sortByDateDescending(occurrences);

        // Checks whether A-Z sorting is selected.
        } else if (selectedSort.equals("Name: A-Z")) {

            // Sorts events alphabetically by name.
            occurrences = eventSearchService.sortByNameAscending(occurrences);

        // Checks whether Z-A sorting is selected.
        } else if (selectedSort.equals("Name: Z-A")) {

            // Sorts events in reverse alphabetical order.
            occurrences = eventSearchService.sortByNameDescending(occurrences);
        }

        // Displays a message when no events are available.
        if (occurrences.isEmpty()) {

            // Makes the empty-list message visible.
            tvNoEvents.setVisibility(View.VISIBLE);

            // Checks whether the message is already attached to a layout.
            if (tvNoEvents.getParent() == null) {
                
                // Adds the message to the event list container.
                eventListContainer.addView(tvNoEvents);
            }

            // Stops rendering because there are no matching events.
            return;
        }

        // Hides the empty-list message when results exist.
        tvNoEvents.setVisibility(View.GONE);

        // Creates a card for each saved event or generated occurrence.
        for (EventOccurrence occurrence : occurrences) {
            
            // Creates a card for the current occurrence.
            addEventCard(occurrence);
        }
    }

    /**
     * Creates an event card using the existing UI design.
     *
     * @param occurrence the event occurrence to display
     */
    private void addEventCard(EventOccurrence occurrence) {

        // Creates a Material Design card for the event.
        MaterialCardView eventCard =
                new MaterialCardView(this);

        // Defines the width and height of the card.
        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dpToPx(64)
                );

        // Adds spacing above the card.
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

        // Creates a row to hold the event information.
        LinearLayout eventRow = new LinearLayout(this);

        // Arranges the row elements horizontally.
        eventRow.setOrientation(LinearLayout.HORIZONTAL);
        
        // Centers the elements vertically.
        eventRow.setGravity(Gravity.CENTER_VERTICAL);

        // Adds padding inside the row.
        eventRow.setPadding(
                dpToPx(12),
                dpToPx(6),
                dpToPx(12),
                dpToPx(6)
        );

        // Displays the event name and recurrence information.
        TextView tvEventName = new TextView(this);

        // Starts the display label with the event name.
        String displayName = occurrence.getName();

        // Checks whether recurrence information should be displayed.
        if (occurrence.getFrequency() != null) {
            
            // Appends a readable recurrence label to the name.
            displayName += " (" +
                    formatFrequency(occurrence.getFrequency()) +
                    ")";
        }

        // Identifies series cards that have no upcoming occurrences.
        if (occurrence.isSeriesFallback()) {
            displayName += " - Series (no upcoming dates)";
        }

        // Sets the completed event label.
        tvEventName.setText(displayName);
        
        // Sets the event name text color.
        tvEventName.setTextColor(0xFF212121);
        
        // Sets the event name text size.
        tvEventName.setTextSize(12);

        // Allows longer event names to wrap within their assigned column.
        tvEventName.setSingleLine(false);
        
        // Disables horizontal scrolling so the name can wrap.
        tvEventName.setHorizontallyScrolling(false);

        // Defines the space assigned to the name column.
        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        2.0f
                );

        // Applies the name column settings.
        tvEventName.setLayoutParams(nameParams);

        // Displays the occurrence date in the application's preferred format.
        TextView tvEventDate = new TextView(this);

        // Converts the stored date to the display format.
        tvEventDate.setText(
                RecurrenceCalculator.displayDate(
                        occurrence.getDate()
                )
        );

        // Sets the date text color.
        tvEventDate.setTextColor(0xFF212121);
        
        // Sets the date text size.
        tvEventDate.setTextSize(13);

        // Defines the space assigned to the date column.
        LinearLayout.LayoutParams dateParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.5f
                );

        // Applies the date column settings.
        tvEventDate.setLayoutParams(dateParams);

        // Displays the scheduled event time.
        TextView tvEventTime = new TextView(this);

        // Displays the saved event time.
        tvEventTime.setText(occurrence.getTime());
        
        // Sets the time text color.
        tvEventTime.setTextColor(0xFF212121);
        
        // Sets the time text size.
        tvEventTime.setTextSize(13);

        // Defines the space assigned to the time column.
        LinearLayout.LayoutParams timeParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1.3f
                );

        // Applies the time column settings.
        tvEventTime.setLayoutParams(timeParams);

        // Creates the button used to edit or delete the selected event.
        MaterialButton btnEditDelete =
                new MaterialButton(this);

        // Sets the button label from string resources.
        btnEditDelete.setText(R.string.edit_delete);
        
        // Sets the button text size.
        btnEditDelete.setTextSize(11);
        
        // Preserves the capitalization of the button label.
        btnEditDelete.setAllCaps(false);
        
        // Keeps the button label on one line.
        btnEditDelete.setSingleLine(true);
        
        // Sets the button text color to white.
        btnEditDelete.setTextColor(0xFFFFFFFF);

        // Applies the purple background color.
        btnEditDelete.setBackgroundTintList(
                ColorStateList.valueOf(0xFF6750A4)
        );

        // Rounds the button corners.
        btnEditDelete.setCornerRadius(dpToPx(21));

        // Sets the button padding.
        btnEditDelete.setPadding(
                dpToPx(2),
                0,
                dpToPx(2),
                0
        );

        // Defines the button height and relative width.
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
         * For recurring events, it also passes the selected occurrence date
         * so the form can identify which occurrence the user selected.
         */
        btnEditDelete.setOnClickListener(v -> {

            // Creates an intent to open the event form.
            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            // Passes the original event ID to the form.
            intent.putExtra(
                    "Event_ID",
                    occurrence.getEventId()
            );

            // Checks whether the card represents an individual occurrence.
            if (!occurrence.isSeriesFallback()) {
                
                // Passes the selected date for occurrence-specific actions.
                intent.putExtra(
                        "Occurrence_Date",
                        occurrence.getDate()
                );
            }

            // Opens the edit and delete screen.
            startActivity(intent);
        });

        // Adds the event information and action button to the card.
        // Adds the name column to the row.
        eventRow.addView(tvEventName);
        
        // Adds the date column to the row.
        eventRow.addView(tvEventDate);
        
        // Adds the time column to the row.
        eventRow.addView(tvEventTime);
        
        // Adds the action button to the row.
        eventRow.addView(btnEditDelete);

        // Places the completed row inside the card.
        eventCard.addView(eventRow);
        
        // Adds the completed card to the event list.
        eventListContainer.addView(eventCard);
    }

    /**
     * Converts recurrence values to readable labels.
     *
     * @param frequency the stored recurrence frequency
     * @return the formatted recurrence label
     */
    private String formatFrequency(String frequency) {

        // Checks for daily recurrence without considering capitalization.
        if ("DAILY".equalsIgnoreCase(frequency)) {
            return "Daily";
        }

        // Checks for weekly recurrence without considering capitalization.
        if ("WEEKLY".equalsIgnoreCase(frequency)) {
            return "Weekly";
        }

        // Checks for monthly recurrence without considering capitalization.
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
     *
     * @param eventDate  the original event start date
     * @param recurrence the recurrence information, or null for one-time events
     * @param exceptions the dates excluded from the recurring series
     * @param todayIso   today's date in ISO format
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

        // Checks whether the original event date is invalid.
        if (startDate == null) {
            
            // Returns false because the schedule cannot be determined.
            return false;
        }

        // Normalizes the start date for comparison with today.
        String startIso =
                RecurrenceCalculator.isoDate(startDate);

        // One-time events occur only on their original scheduled date.
        if (recurrence == null) {
           
           // Checks whether the one-time event date matches today.
            return startIso.equals(todayIso);
        }

        // Generates today's occurrence using the series recurrence rules.
        // Stores the dates generated for today's search range.
        List<String> occurrences =
                RecurrenceCalculator.generateOccurrences(
                        startIso,
                        recurrence.frequency,
                        recurrence.endDate,
                        
                        // Uses today as the beginning of the range.
                        todayIso,
                        
                        // Uses today as the end of the range.
                        todayIso,
                        exceptions
                );

        // Checks whether today appears in the generated dates.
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

        // Reads the current user's SMS setting, defaulting to disabled.
        boolean smsEnabled = preferences.getBoolean(
                "SmsEnabled_" + currentUserId,
                false
        );

        // Stops if the user has disabled SMS notifications.
        if (!smsEnabled) {
            
            // Stops before attempting to send a message.
            return;
        }

        // Checks whether Android currently grants SMS permission.
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) != PackageManager.PERMISSION_GRANTED) {
            
            // Stops when the required permission is missing.
            return;
        }

        // Retrieves the username associated with the current session.
        String username = preferences.getString(
                "CurrentUsername",
                ""
        );

        // Stops if the current user's username is empty.
        if (username.isEmpty()) {
            return;
        }

        // Retrieves the phone number associated with the user's account.
        String phoneNumber =
                databaseHelper.getPhoneNumber(username);

        // Checks whether a recipient phone number is available.
        if (phoneNumber == null ||
                phoneNumber.isEmpty()) {
            
            // Stops because a recipient is required.
            return;
        }

        // Prepares today's date for comparing scheduled occurrences.
        Calendar today = Calendar.getInstance();
        
        // Removes the time component for date-only comparisons.
        clearTime(today);

        // Formats today's date for recurrence and reminder keys.
        String todayIso =
                RecurrenceCalculator.isoDate(today.getTime());

        // Checks each event belonging to the current user.
        // Opens the current user's event cursor and closes it automatically afterward.
        try (Cursor cursor = databaseHelper.getAllEvents(
                currentUserId)) {

            // Retrieves the event ID column position.
            int idIndex = cursor.getColumnIndexOrThrow(
                    "Event_ID"
            );

            // Retrieves the event name column position.
            int nameIndex = cursor.getColumnIndexOrThrow(
                    "Event_Name"
            );

            // Retrieves the event date column position.
            int dateIndex = cursor.getColumnIndexOrThrow(
                    "Event_Date"
            );

            // Retrieves the event time column position.
            int timeIndex = cursor.getColumnIndexOrThrow(
                    "Event_Time"
            );

            // Processes each saved event for reminder eligibility.
            while (cursor.moveToNext()) {

                // Reads the event ID for the reminder key.
                int eventId = cursor.getInt(idIndex);
                
                // Reads the name used in the reminder message.
                String eventName = cursor.getString(nameIndex);
                
                // Reads the date used to check the schedule.
                String eventDate = cursor.getString(dateIndex);
                
                // Reads the time used in the reminder message.
                String eventTime = cursor.getString(timeIndex);

                // Retrieves recurrence information for the current event.
                DatabaseHelper.Recurrence recurrence =
                        databaseHelper.getRecurrence(
                                currentUserId,
                                eventId
                        );

                // Defaults to no skipped dates for one-time events.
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
                    
                    // Moves to the next event when today is not a scheduled date.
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

                // Checks whether a reminder request has already succeeded today.
                boolean reminderSent =
                        preferences.getBoolean(
                                reminderKey,
                                false
                        );

                // Checks the saved reminder flag.
                if (reminderSent) {
                    
                    // Skips the event to avoid sending another reminder.
                    continue;
                }

                // Attempts to send the reminder for the scheduled event.
                boolean sent = sendSmsReminder(
                        phoneNumber,
                        eventName,
                        eventTime
                );

                // Checks whether the send request completed without an immediate error.
                if (sent) {

                    // Opens the preferences editor to record the send request.
                    preferences.edit()
                            .putBoolean(
                                    
                                    // Uses the event-specific daily reminder key.
                                    reminderKey,
                                    true
                            )
                            
                            // Applies the saved reminder flag.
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
     *
     * @param phoneNumber the recipient's phone number
     * @param eventName   the name of the scheduled event
     * @param eventTime   the scheduled event time
     * @return true if the send request completes without an exception
     */
    private boolean sendSmsReminder(
            String phoneNumber,
            String eventName,
            String eventTime) {

        // Builds the reminder message using the event information.
        // Creates the message using the saved name and time.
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

            // Checks whether the SMS service is available.
            if (smsManager == null) {
                
                // Reports failure when the service is unavailable.
                return false;
            }

            // Submits the message to the Android SMS service.
            smsManager.sendTextMessage(
                    
                    // Passes the recipient phone number.
                    phoneNumber,
                    null,
                    
                    // Passes the reminder message text.
                    message,
                    null,
                    null
            );

            // Reports that the send request completed without an immediate exception.
            return true;

        // Handles exceptions raised while requesting an SMS send.
        } catch (Exception ex) {

            // Reports failure so the reminder is not marked as sent.
            return false;
        }
    }

    /**
     * Removes the time portion of a Calendar value.
     * This allows date comparisons to use calendar days
     * without being affected by the current time.
     *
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
     *
     * @param dp the measurement in density-independent pixels
     * @return the corresponding screen pixel value
     */
    private int dpToPx(int dp) {

        // Multiplies the measurement by the screen density and converts it to an integer.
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
            
            // Closes the helper to release database resources.
            databaseHelper.close();
        }

        // Calls the parent class to complete activity destruction.
        super.onDestroy();
    }
}