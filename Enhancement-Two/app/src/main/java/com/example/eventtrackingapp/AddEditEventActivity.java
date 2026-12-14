package com.example.eventtrackingapp;

// Imports SharedPreferences to retrieve saved user information.
import android.content.SharedPreferences;

// Imports Cursor to read event records from the database.
import android.database.Cursor;

// Imports Bundle to receive saved activity state.
import android.os.Bundle;

// Imports View to manage the visibility of form controls.
import android.view.View;

// Imports AdapterView to handle repeat dropdown selections.
import android.widget.AdapterView;

// Imports Button to access the form buttons.
import android.widget.Button;

// Imports EditText to access the event input fields.
import android.widget.EditText;

// Imports LinearLayout to access the repeat end-date container.
import android.widget.LinearLayout;

// Imports Spinner to access the repeat dropdown.
import android.widget.Spinner;

// Imports TextView to display the recurring event notice.
import android.widget.TextView;

// Imports Toast to display short messages.
import android.widget.Toast;

// Imports EdgeToEdge to enable edge-to-edge display.
import androidx.activity.EdgeToEdge;

// Imports AlertDialog to display the rescheduling confirmation.
import androidx.appcompat.app.AlertDialog;

// Imports AppCompatActivity as the base activity class.
import androidx.appcompat.app.AppCompatActivity;

// Imports Insets to access system bar spacing.
import androidx.core.graphics.Insets;

// Imports ViewCompat to apply spacing to the layout.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to identify the system bars.
import androidx.core.view.WindowInsetsCompat;

// Imports Date to represent a parsed occurrence date.
import java.util.Date;

// Imports Locale to use consistent AM and PM capitalization.
import java.util.Locale;

/**
 * Handles creating and editing events, including recurring events.
 * Uses separate classes for form data, validation, date and time
 * selection, and event deletion.
 */
public class AddEditEventActivity extends AppCompatActivity {

    // Keeps the frequency options in the same order as the repeat dropdown.
    private static final String[] FREQUENCIES = {
            
            // Uses null for events that do not repeat.
            null, "DAILY", "WEEKLY", "MONTHLY"
    };

    // Form fields for entering event information.
    // Stores the field used to enter the event name.
    private EditText etEventName;
    
    // Stores the field used to display the event date.
    private EditText etEventDate;
    
    // Stores the field used to display the event time.
    private EditText etEventTime;
    
    // Stores the field used to enter additional event details.
    private EditText etEventDetails;
    
    // Stores the field used to display the optional repeat end date.
    private EditText etRepeatEndDate;

    // Controls for selecting and displaying recurrence settings.
    // Stores the dropdown used to select a repeat frequency.
    private Spinner spRepeat;
    
    // Stores the layout containing the repeat end-date controls.
    private LinearLayout repeatEndContainer;
    
    // Stores the notice displayed when editing a recurring event.
    private TextView tvRecurringEditNotice;

    // Helper classes for database access, date selection, and event deletion.
    // Provides access to saved event information.
    private DatabaseHelper databaseHelper;
    
    // Handles date and time selection.
    private EventDateTimePicker dateTimePicker;
    
    // Handles event and occurrence deletion.
    private EventDeletionHandler deletionHandler;

    // IDs used to identify the current user and selected event.
    // Uses -1 until the current user's ID is retrieved.
    private int currentUserId = -1;
    
    // Uses -1 when creating a new event.
    private int eventId = -1;

    // Tracks the selected occurrence and original event information.
    // Stores the date of the occurrence selected by the user.
    private String selectedOccurrenceDate;
    
    // Preserves the original start date of the event series.
    private String originalEventStartDate;
    
    // Preserves the original event time for comparison.
    private String originalEventTime;

    // Tracks whether the event is recurring and if the series start date has changed.
    // Tracks whether the saved event was recurring.
    private boolean originallyRecurring = false;
    
    // Tracks whether the user opened a recurring occurrence.
    private boolean viewingRecurringOccurrence = false;
    
    // Tracks whether a new series start date was selected.
    private boolean seriesStartDateChanged = false;

    // Stores the selected event time for validation and editing.
    // Stores the selected hour in 24-hour format.
    private int selectedHour = -1;
    
    // Stores the selected minute.
    private int selectedMinute = -1;

    /**
     * Sets up the event form when the activity opens.
     * Loads the current user, initializes the form controls,
     * and determines whether to create or edit an event.
     * @param savedInstanceState the saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Runs the parent activity's initialization.
        super.onCreate(savedInstanceState);

        // Sets up the activity layout and adjusts it for the system bars.
        EdgeToEdge.enable(this);
        
        // Loads the add or edit event layout.
        setContentView(R.layout.activity_add_edit_event);

        // Adds a listener to adjust the layout around the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {
                    
                    // Retrieves the space occupied by the system bars.
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    // Applies padding to keep the form clear of the system bars.
                    view.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    // Returns the insets after applying the padding.
                    return insets;
                }
        );

        // Connects the form controls and sets up the database and date picker.
        initializeViews();

        // Creates the helper used to access the database.
        databaseHelper = new DatabaseHelper(this);
        
        // Creates the helper used to display date and time pickers.
        dateTimePicker = new EventDateTimePicker(this);

        // Gets the logged-in user's ID from the saved app preferences.
        SharedPreferences preferences = getSharedPreferences(
                "AppPreferences",
                MODE_PRIVATE
        );

        // Retrieves the saved user ID or uses -1 if it is missing.
        currentUserId = preferences.getInt(
                "CurrentUserId",
                -1
        );

        // Closes the activity if the logged-in user's information is missing.
        if (currentUserId == -1) {
            
            // Notifies the user that their information is unavailable.
            showMessage("User information could not be found.");
            
            // Closes the form to prevent editing without a user ID.
            finish();
            
            // Stops the remaining activity setup.
            return;
        }

        // Sets up the handler for deleting events or individual recurring occurrences.
        deletionHandler = new EventDeletionHandler(
                this,
                databaseHelper,
                currentUserId,
                
                // Defines how the activity responds to deletion results.
                new EventDeletionHandler.DeletionCallback() {
                    @Override
                    public void showMessage(String message) {
                        
                        // Passes the deletion message to the activity's message method.
                        AddEditEventActivity.this.showMessage(message);
                    }

                    @Override
                    public void onDeletionComplete() {
                        
                        // Closes the form after deletion is complete.
                        finish();
                    }
                }
        );

        // Gets the event ID and selected occurrence date from the previous screen.
        eventId = getIntent().getIntExtra("Event_ID", -1);

        // Retrieves the date of the occurrence selected on the previous screen.
        selectedOccurrenceDate = getIntent().getStringExtra(
                "Occurrence_Date"
        );

        // Connects the form controls to their actions.
        configureListeners();

        // Loads the event if editing, or hides the delete button for a new event.
        if (eventId != -1) {
            
            // Displays the delete button when editing an existing event.
            findViewById(R.id.btnDeleteEvent)
                    .setVisibility(View.VISIBLE);

            // Loads the saved event information into the form.
            loadEvent();
        } else {
            
            // Hides the delete button when creating a new event.
            findViewById(R.id.btnDeleteEvent)
                    .setVisibility(View.GONE);
        }

        // Shows or hides the repeat end-date field based on the selected repeat option.
        updateRepeatVisibility();
    }

    /**
     * Connects the form fields to their layout elements.
     */
    private void initializeViews() {

        // Connects the event information fields to the layout.
        // Connects the event name field.
        etEventName = findViewById(R.id.etEventName);
        
        // Connects the event date field.
        etEventDate = findViewById(R.id.etEventDate);
        
        // Connects the event time field.
        etEventTime = findViewById(R.id.etEventTime);
        
        // Connects the event details field.
        etEventDetails = findViewById(R.id.etEventDetails);
        
        // Connects the repeat end-date field.
        etRepeatEndDate = findViewById(R.id.etRepeatEndDate);

        // Connects the controls used to manage recurring events.
        // Connects the repeat dropdown.
        spRepeat = findViewById(R.id.spRepeat);
        
        // Connects the recurring event notice.
        tvRecurringEditNotice = findViewById(R.id.tvRecurringEditNotice);

        // Connects the container holding the repeat end-date controls.
        repeatEndContainer = findViewById(
                R.id.repeatEndContainer
        );
    }

    /**
     * Configures form controls and user actions.
     */
    private void configureListeners() {

        // Updates the repeat end-date field when the repeat option changes.
        spRepeat.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        
                        // Updates the form after a repeat option is selected.
                        updateRepeatVisibility();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                        
                        // Updates the form when no option is selected.
                        updateRepeatVisibility();
                    }
                }
        );

        // Opens the date and time pickers when the user selects a field.
        // Opens the event date picker when the date field is selected.
        etEventDate.setOnClickListener(
                view -> selectEventDate()
        );

        // Opens the time picker when the time field is selected.
        etEventTime.setOnClickListener(
                view -> selectEventTime()
        );

        // Opens the repeat end-date picker when its field is selected.
        etRepeatEndDate.setOnClickListener(
                view -> selectRepeatEndDate()
        );

        // Allows the user to clear the repeat end date if they no longer want one.
        Button btnClearRepeatEnd = findViewById(
                R.id.btnClearRepeatEnd
        );

        // Clears the end-date field when the button is selected.
        btnClearRepeatEnd.setOnClickListener(
                view -> etRepeatEndDate.setText("")
        );

        // Validates and saves the event when the user selects Save.
        Button btnSaveEvent = findViewById(
                R.id.btnSaveEvent
        );

        // Calls the save method when the save button is selected.
        btnSaveEvent.setOnClickListener(
                view -> saveEvent()
        );

        // Passes the event ID and selected occurrence to the deletion handler.
        Button btnDeleteEvent = findViewById(
                R.id.btnDeleteEvent
        );

        // Calls the deletion handler when the delete button is selected.
        btnDeleteEvent.setOnClickListener(
                view -> deletionHandler.deleteEvent(
                        eventId,
                        selectedOccurrenceDate
                )
        );

        // Closes the event form without saving any changes.
        Button btnCancelEvent = findViewById(
                R.id.btnCancelEvent
        );

        // Closes the activity when the cancel button is selected.
        btnCancelEvent.setOnClickListener(
                view -> finish()
        );
    }

    /**
     * Shows the repeat end-date field when a recurring option is selected.
     */
    private void updateRepeatVisibility() {

        // Checks if the user selected a recurring event option.
        boolean recurring =
                spRepeat.getSelectedItemPosition() > 0;

        // Displays the end-date controls only for recurring events.
        repeatEndContainer.setVisibility(
                recurring ? View.VISIBLE : View.GONE
        );
    }

    /**
     * Loads an existing event and its recurrence settings.
     * Keeps the original series start date separate from the
     * occurrence selected by the user.
     */
    private void loadEvent() {

        // Gets the selected event from the database for the current user.
        // Automatically closes the cursor when the query is finished.
        try (Cursor cursor = databaseHelper.getEvent(
                currentUserId,
                eventId)) {

            // Closes the activity if the selected event cannot be found.
            if (!cursor.moveToFirst()) {
                
                // Notifies the user that the event is missing.
                showMessage("Event could not be found.");
                
                // Closes the form because the event cannot be loaded.
                finish();
                
                // Stops loading the event.
                return;
            }

            // Reads the event name, date, time, and details from the database.
            // Reads the saved event name.
            String name = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Name")
            );

            // Reads the saved event date.
            String date = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Date")
            );

            // Reads the saved event time.
            String time = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Time")
            );

            // Reads the saved event details.
            String details = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Details")
            );

            // Keeps the original date and time to check for changes when editing.
            originalEventStartDate = date;
            
            // Preserves the saved time to check for changes later.
            originalEventTime = time;

            // Displays the saved event information in the form.
            // Displays the saved event name.
            etEventName.setText(name);

            // Formats the saved date for display in the form.
            etEventDate.setText(
                    RecurrenceCalculator.displayDate(date)
            );

            // Displays the saved event time.
            etEventTime.setText(time);
            
            // Displays the saved event details.
            etEventDetails.setText(details);

            // Converts the saved time into values used by the time picker.
            setSelectedTime(time);
        }

        // Checks whether the event has saved recurrence settings.
        DatabaseHelper.Recurrence recurrence =
                databaseHelper.getRecurrence(
                        currentUserId,
                        eventId
                );

        // Tracks whether the event was already recurring before any changes were made.
        originallyRecurring = recurrence != null;

        // Shows the notice only when editing an existing recurring event.
        tvRecurringEditNotice.setVisibility(
                originallyRecurring ? View.VISIBLE : View.GONE
        );

        // Displays the saved repeat frequency and end date, if the event is recurring.
        if (recurrence == null) {
            
            // Selects the nonrecurring option when no recurrence exists.
            spRepeat.setSelection(0);
            
            // Clears the end date for a nonrecurring event.
            etRepeatEndDate.setText("");
        } else {

            // Finds the dropdown option that matches the saved repeat frequency.
            // Defaults to the nonrecurring dropdown option.
            int position = 0;

            // Searches the supported recurring frequencies.
            for (int i = 1; i < FREQUENCIES.length; i++) {
                
                // Checks whether the frequency matches the saved setting.
                if (FREQUENCIES[i].equals(
                        recurrence.frequency)) {
                    
                    // Stores the matching dropdown position.
                    position = i;
                    
                    // Stops searching after finding the matching frequency.
                    break;
                }
            }

            // Selects the saved repeat frequency and displays its end date.
            spRepeat.setSelection(position);

            // Formats the saved recurrence end date for display.
            etRepeatEndDate.setText(
                    RecurrenceCalculator.displayDate(
                            recurrence.endDate
                    )
            );
        }

        // Displays the selected occurrence without changing the original series start date.
        if (recurrence != null &&
                selectedOccurrenceDate != null) {

            // Attempts to convert the selected occurrence date into a Date object.
            Date occurrence =
                    RecurrenceCalculator.tryParseDate(
                            selectedOccurrenceDate
                    );

            // Only displays the selected occurrence if its date is valid.
            if (occurrence != null) {
                
                // Records that the user is viewing a recurring occurrence.
                viewingRecurringOccurrence = true;

                
                // Displays the occurrence date instead of the series start date.
                etEventDate.setText(
                        RecurrenceCalculator.displayDate(
                                selectedOccurrenceDate
                        )
                );
            }
        }

        // Updates the end-date controls after loading recurrence settings.
        updateRepeatVisibility();
    }

    /**
     * Converts a saved 12-hour time into 24-hour values for validation.
     * @param time the saved event time.
     */
    private void setSelectedTime(String time) {

        // Resets the selected time before checking the saved time.
        selectedHour = -1;
        
        // Resets the minute to indicate that no valid time is selected.
        selectedMinute = -1;

        // Checks whether a saved time was provided.
        if (time == null) {
            
            // Stops processing when there is no saved time.
            return;
        }

        // Splits the saved time into its hour, minute, and AM/PM values.
        try {
            
            // Separates the time from the AM or PM value.
            String[] parts = time.trim().split("\\s+");

            // Checks that both parts of the time are present.
            if (parts.length != 2) {
                
                // Stops processing an incorrectly formatted time.
                return;
            }

            // Separates the hour and minute at the colon.
            String[] hourMinute = parts[0].split(":");

            // Checks that both the hour and minute are present.
            if (hourMinute.length != 2) {
                
                // Stops processing when either part is missing.
                return;
            }

            // Checks that the saved hour and minute are within a valid range.
            // Converts the hour into an integer.
            int hour = Integer.parseInt(hourMinute[0]);
            
            // Converts the minute into an integer.
            int minute = Integer.parseInt(hourMinute[1]);

            // Rejects hours outside 1 through 12 or minutes outside 0 through 59.
            if (hour < 1 || hour > 12 ||
                    minute < 0 || minute > 59) {
                
                // Stops processing when the time is outside the valid range.
                return;
            }

            // Checks that the saved time includes a valid AM or PM value.
            // Converts the AM or PM value to uppercase.
            String period =
                    parts[1].toUpperCase(Locale.US);

            // Rejects values other than AM and PM.
            if (!period.equals("AM") &&
                    !period.equals("PM")) {
                
                // Stops processing when the period is invalid.
                return;
            }

            // Converts the saved 12-hour time into 24-hour time.
            // Converts 12 to 0 before adjusting for PM.
            hour %= 12;

            // Checks whether the saved time is in the afternoon or evening.
            if (period.equals("PM")) {

                // Adds 12 hours to convert PM to 24-hour time.
                hour += 12;
            }

            // Stores the converted hour and minute for editing and validation.
            selectedHour = hour;
            
            // Stores the validated minute.
            selectedMinute = minute;

        // Resets the time values if the saved time cannot be converted into numbers.
        } catch (NumberFormatException exception) {
            
            // Clears the hour after a number conversion error.
            selectedHour = -1;
            
            // Clears the minute after a number conversion error.
            selectedMinute = -1;
        }
    }

    /**
     * Opens the event date picker.
     * When editing a recurring occurrence, the picker starts with
     * the original series date so the entire series can be rescheduled.
     */
    private void selectEventDate() {

        // Starts with the date currently displayed in the event form.
        String dateToDisplay =
                etEventDate.getText().toString();

        // Uses the original series start date if the user has not changed it.
        if (viewingRecurringOccurrence &&
                !seriesStartDateChanged &&
                originalEventStartDate != null) {

            // Uses the original series date as the starting date for the picker.
            dateToDisplay = originalEventStartDate;
        }

        // Opens the date picker using the selected starting date.
        dateTimePicker.showEventDatePicker(
                dateToDisplay,
                
                // Indicates whether the user is creating a new event.
                eventId == -1,
                (date, year, month, day) -> {

                    // Displays the date chosen by the user.
                    etEventDate.setText(date);

                    // Tracks when the user selects a new start date for a recurring series.
                    if (viewingRecurringOccurrence) {
                        
                        // Records that the user selected a series start date.
                        seriesStartDateChanged = true;
                    }
                }
        );
    }

    /**
     * Opens the event time picker.
     */
    private void selectEventTime() {

        // Opens the time picker and updates the selected time when the user makes a choice.
        dateTimePicker.showEventTimePicker(
                
                // Passes the currently selected hour to the picker.
                selectedHour,
                
                // Passes the currently selected minute to the picker.
                selectedMinute,
                (time, hour, minute) -> {

                    // Stores the hour returned by the picker.
                    selectedHour = hour;
                    
                    // Stores the minute returned by the picker.
                    selectedMinute = minute;

                    // Displays the formatted time selected by the user.
                    etEventTime.setText(time);
                }
        );
    }

    /**
     * Opens the optional repeat end-date picker.
     * Prevents selecting an end date before the series start date.
     */
    private void selectRepeatEndDate() {

        // Gets the series start date to prevent selecting an earlier end date.
        String seriesStartDate =
                getEffectiveStartDate();

        // Opens the date picker and updates the repeat end date when selected.
        dateTimePicker.showRepeatEndDatePicker(
                
                // Passes the current end date to the picker.
                etRepeatEndDate.getText().toString(),
                
                // Passes the series start date as the lower date limit.
                seriesStartDate,
                (date, year, month, day) ->
                        
                        // Displays the end date selected by the user.
                        etRepeatEndDate.setText(date)
        );
    }

    /**
     * Gets the start date to use when saving the event.
     * Keeps the original series start date unless the user changes it.
     * @return the event start date.
     */
    private String getEffectiveStartDate() {

        // Keeps the original series start date when editing an occurrence unless it was changed.
        if (viewingRecurringOccurrence &&
                !seriesStartDateChanged &&
                originalEventStartDate != null) {

            // Returns the original start date to avoid moving the series unintentionally.
            return originalEventStartDate;
        }

        // Uses the date entered in the form when the original start date does not need to be preserved.
        return etEventDate.getText().toString().trim();
    }

    /**
     * Collects the information entered in the event form.
     * @return an EventFormData object containing the form values
     */
    private EventFormData collectFormData() {

        // Gets the selected repeat option and its matching frequency.
        int repeatPosition =
                spRepeat.getSelectedItemPosition();

        // Retrieves the frequency matching the selected dropdown position.
        String frequency = FREQUENCIES[repeatPosition];

        // Collects the event details and recurrence settings into one object.
        return new EventFormData(
                
                // Collects the event name and removes extra whitespace.
                etEventName.getText().toString().trim(),
               
                // Collects the start date to use when saving the event.
                getEffectiveStartDate(),
                
                // Collects the displayed event time.
                etEventTime.getText().toString().trim(),
                
                // Collects the optional event details.
                etEventDetails.getText().toString().trim(),
                
                // Includes the selected repeat frequency.
                frequency,
                
                // Collects the optional repeat end date.
                etRepeatEndDate.getText().toString().trim()
        );
    }

    /**
     * Validates the event information before saving.
     * Uses EventValidator to check the event details and
     * asks for confirmation when rescheduling a recurring series.
     */
    private void saveEvent() {

        // Gets the selected repeat option to check if it is valid.
        int repeatPosition =
                spRepeat.getSelectedItemPosition();

        // Checks that the selected repeat option is valid before saving.
        if (repeatPosition < 0 ||
                repeatPosition >= FREQUENCIES.length) {

            // Asks the user to select a valid repeat option.
            showMessage("Please select a repeat option.");
            
            // Stops saving before accessing the frequency array.
            return;
        }

        // Collects the information entered in the event form.
        EventFormData formData = collectFormData();

        // Checks that the required event information has been entered.
        if (formData.getName().isEmpty() ||
                formData.getStartDate().isEmpty() ||
                formData.getTime().isEmpty()) {

            // Notifies the user that required information is missing.
            showMessage(
                    "Please enter the event name, date, and time."
            );
            
            // Stops saving until the required fields are completed.
            return;
        }

        // Checks whether the user is creating a new event or editing an existing one.
        boolean isNewEvent = eventId == -1;

        // Validates the event details and checks for changes to a recurring series.
        EventValidator.ValidationResult result =
                EventValidator.validate(
                        
                        // Passes the event name for validation.
                        formData.getName(),
                        
                        // Passes the effective event start date.
                        formData.getStartDate(),
                        
                        // Passes the selected hour.
                        selectedHour,
                        
                        // Passes the selected minute.
                        selectedMinute,
                        
                        // Passes the selected repeat frequency.
                        formData.getFrequency(),
                        
                        // Passes the optional repeat end date.
                        formData.getEndDate(),
                        
                        // Indicates whether this is a new event.
                        isNewEvent,
                        
                        // Indicates whether the original event was recurring.
                        originallyRecurring,
                        
                        // Passes the original start date for comparison.
                        originalEventStartDate,
                        
                        // Passes the original time for comparison.
                        originalEventTime
                );

        // Displays an error message and stops saving if the event information is invalid.
        if (!result.valid) {
            
            // Displays the message returned by the validator.
            showMessage(result.errorMessage);
            
            // Stops saving when validation fails.
            return;
        }

        // Uses the validated dates instead of the dates displayed in the form.
        formData.setStartDate(result.startDate);
        
        // Stores the validated repeat end date.
        formData.setEndDate(result.endDate);

        // Asks for confirmation before rescheduling an entire recurring series.
        if (result.reschedulingSeries) {

            // Creates the confirmation dialog.
            new AlertDialog.Builder(this)
                    
                    // Sets the title of the confirmation dialog.
                    .setTitle("Reschedule Recurring Series?")
                    
                    // Explains that the change affects the entire series.
                    .setMessage(
                            "Changing the start date will " +
                            "reschedule the entire recurring " +
                            "series, not just the selected " +
                            "occurrence. Continue?"
                    )
                    
                    // Allows the user to cancel without saving.
                    .setNegativeButton("Cancel", null)
                    
                    // Provides an option to confirm the series update.
                    .setPositiveButton(
                            "Update Series",
                            (dialog, which) ->
                                    
                                    // Saves the event only after the user confirms.
                                    persistEvent(
                                            formData,
                                            !isNewEvent
                                    )
                    )
                    
                    // Displays the confirmation dialog.
                    .show();

        } else {

            // Saves the event when the recurring series does not need to be rescheduled.
            persistEvent(
                    formData,
                    !isNewEvent
            );
        }
    }

    /**
     * Saves the validated event and recurrence settings to the database.
     * @param formData the validated event information
     * @param editing whether an existing event is being updated
     */
    private void persistEvent(
            EventFormData formData,
            boolean editing) {

        // Saves the event details and recurrence settings together in the database.
        int savedId =
                databaseHelper.saveEventWithRecurrence(
                        
                        // Passes the current user ID to the database helper.
                        currentUserId,
                        
                        // Passes the event ID to identify a new or existing event.
                        eventId,
                        
                        // Passes the validated event name.
                        formData.getName(),
                        
                        // Passes the validated start date.
                        formData.getStartDate(),
                        
                        // Passes the event time.
                        formData.getTime(),
                        
                        // Passes the optional event details.
                        formData.getDetails(),
                        
                        // Passes the selected repeat frequency.
                        formData.getFrequency(),
                        
                        // Passes the validated repeat end date.
                        formData.getEndDate()
                );

        // Displays an error message and stops if the event could not be saved.
        if (savedId == -1) {

            // Notifies the user that the save was unsuccessful.
            showMessage(
                    "Event could not be saved. " +
                    "Check for a duplicate or invalid information."
            );
            
            // Stops processing the unsuccessful save.
            return;
        }

        // Updates the event ID after the event is successfully saved.
        eventId = savedId;

        // Displays a message confirming whether the event was created or updated.
        showMessage(
                editing
                        ? "Event updated successfully."
                        : "Event saved successfully."
        );

        // Closes the form after the event is saved.
        finish();
    }

    /**
     * Displays a short message to the user.
     * @param message the message to display
     */
    private void showMessage(String message) {

        // Creates a short Toast message and displays it to the user.
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    /**
     * Closes the database helper when the activity is destroyed.
     */
    @Override
    protected void onDestroy() {

        // Checks that the database helper was initialized.
        if (databaseHelper != null) {
            
            // Closes the database helper to release its resources.
            databaseHelper.close();
        }

        // Runs the parent activity's cleanup.
        super.onDestroy();
    }
}