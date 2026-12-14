package com.example.eventtrackingapp;

// Imports SharedPreferences to retrieve saved user information.
import android.content.SharedPreferences;

// Imports Cursor to read information from the database.
import android.database.Cursor;

// Imports Bundle to access the saved activity state.
import android.os.Bundle;

// Imports View to manage the visibility of layout elements.
import android.view.View;

// Imports AdapterView to handle dropdown selections.
import android.widget.AdapterView;

// Imports Button to access the form buttons.
import android.widget.Button;

// Imports EditText to access the form fields.
import android.widget.EditText;

// Imports LinearLayout to access the repeat end-date container.
import android.widget.LinearLayout;

// Imports Spinner to access the repeat dropdown.
import android.widget.Spinner;

// Imports TextView to display the recurring event notice.
import android.widget.TextView;

// Imports Toast to display short messages to the user.
import android.widget.Toast;

// Imports EdgeToEdge to enable edge-to-edge display.
import androidx.activity.EdgeToEdge;

// Imports AlertDialog to display confirmation messages.
import androidx.appcompat.app.AlertDialog;

// Imports AppCompatActivity as the base class for the activity.
import androidx.appcompat.app.AppCompatActivity;

// Imports Insets to access system bar spacing.
import androidx.core.graphics.Insets;

// Imports ViewCompat to adjust the layout.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to access system bar information.
import androidx.core.view.WindowInsetsCompat;

// Imports Date to work with event dates.
import java.util.Date;

// Imports Locale to maintain consistent time formatting.
import java.util.Locale;

/**
 * Handles creating and editing events, including recurring events.
 * Uses separate classes for form data, validation, date and time
 * selection, and event deletion.
 */
public class AddEditEventActivity extends AppCompatActivity {

    // Keeps the frequency options in the same order as the repeat dropdown.
    // Uses null to represent an event that does not repeat.
    private static final String[] FREQUENCIES = {
            null, "DAILY", "WEEKLY", "MONTHLY"
    };

    // Stores the field used to enter the event name.
    private EditText etEventName;

    // Stores the field used to display the selected event date.
    private EditText etEventDate;

    // Stores the field used to display the selected event time.
    private EditText etEventTime;

    // Stores the field used to enter additional event details.
    private EditText etEventDetails;

    // Stores the field used to display the optional repeat end date.
    private EditText etRepeatEndDate;

    // Stores the dropdown used to select the repeat frequency.
    private Spinner spRepeat;

    // Stores the layout containing the repeat end-date controls.
    private LinearLayout repeatEndContainer;

    // Stores the notice displayed when editing a recurring event.
    private TextView tvRecurringEditNotice;

    // Provides access to the database and saved event information.
    private DatabaseHelper databaseHelper;

    // Handles the selection of event dates and times.
    private EventDateTimePicker dateTimePicker;

    // Handles the deletion of events and recurring occurrences.
    private EventDeletionHandler deletionHandler;

    // Stores the ID of the logged-in user.
    // Uses -1 until the user's ID is retrieved.
    private int currentUserId = -1;

    // Stores the ID of the event being edited.
    // Uses -1 when creating a new event.
    private int eventId = -1;

    // Stores the date of the occurrence selected by the user.
    private String selectedOccurrenceDate;

    // Stores the original start date of the event series.
    private String originalEventStartDate;

    // Stores the original event time for comparison when editing.
    private String originalEventTime;

    // Tracks whether the event was recurring before it was edited.
    private boolean originallyRecurring = false;

    // Tracks whether the user is viewing a recurring occurrence.
    private boolean viewingRecurringOccurrence = false;

    // Tracks whether the user has selected a new series start date.
    private boolean seriesStartDateChanged = false;

    // Stores the selected hour in 24-hour format.
    // Uses -1 until a valid hour is selected or loaded.
    private int selectedHour = -1;

    // Stores the selected minute.
    // Uses -1 until a valid minute is selected or loaded.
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

        // Enables edge-to-edge display.
        EdgeToEdge.enable(this);

        // Loads the layout for the add or edit event screen.
        setContentView(R.layout.activity_add_edit_event);

        // Adjusts the layout to account for the device's system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    // Gets the space occupied by the system bars.
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    // Applies padding to prevent the layout from overlapping the system bars.
                    view.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    // Returns the insets after adjusting the layout.
                    return insets;
                }
        );

        // Connects the form controls to their layout elements.
        initializeViews();

        // Creates the helper used to access the database.
        databaseHelper = new DatabaseHelper(this);

        // Creates the helper used to display date and time pickers.
        dateTimePicker = new EventDateTimePicker(this);

        // Retrieves the application's saved preferences.
        // Uses MODE_PRIVATE to restrict access to the application's preferences.
        SharedPreferences preferences = getSharedPreferences(
                "AppPreferences",
                MODE_PRIVATE
        );

        // Gets the logged-in user's ID from the saved preferences.
        // Uses -1 if the user ID cannot be found.
        currentUserId = preferences.getInt(
                "CurrentUserId",
                -1
        );

        // Checks whether the logged-in user's information is missing.
        if (currentUserId == -1) {

            // Notifies the user that their information could not be found.
            showMessage("User information could not be found.");

            // Closes the activity when the user ID is unavailable.
            finish();

            // Stops the remaining activity setup.
            return;
        }

        // Sets up the handler for deleting events or individual recurring occurrences.
        deletionHandler = new EventDeletionHandler(

                // Passes the current activity to the deletion handler.
                this,

                // Provides access to the database.
                databaseHelper,

                // Provides the ID of the logged-in user.
                currentUserId,

                // Defines how the activity responds to deletion results.
                new EventDeletionHandler.DeletionCallback() {

                    // Handles messages returned by the deletion handler.
                    @Override
                    public void showMessage(String message) {

                        // Displays the message using the activity's showMessage method.
                        AddEditEventActivity.this.showMessage(message);
                    }

                    // Handles the completion of an event deletion.
                    @Override
                    public void onDeletionComplete() {

                        // Closes the event form after deletion is complete.
                        finish();
                    }
                }
        );

        // Gets the event ID from the previous screen.
        // Uses -1 when the user is creating a new event.
        eventId = getIntent().getIntExtra("Event_ID", -1);

        // Gets the date of the occurrence selected on the previous screen.
        selectedOccurrenceDate = getIntent().getStringExtra(
                "Occurrence_Date"
        );

        // Connects the form controls to their actions.
        configureListeners();

        // Checks whether the user is editing an existing event.
        if (eventId != -1) {

            // Displays the delete button when editing an event.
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

        // Connects the event name field to the layout.
        etEventName = findViewById(R.id.etEventName);

        // Connects the event date field to the layout.
        etEventDate = findViewById(R.id.etEventDate);

        // Connects the event time field to the layout.
        etEventTime = findViewById(R.id.etEventTime);

        // Connects the event details field to the layout.
        etEventDetails = findViewById(R.id.etEventDetails);

        // Connects the repeat end-date field to the layout.
        etRepeatEndDate = findViewById(R.id.etRepeatEndDate);

        // Connects the repeat dropdown to the layout.
        spRepeat = findViewById(R.id.spRepeat);

        // Connects the recurring event notice to the layout.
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

        // Adds a listener to detect changes to the repeat dropdown.
        spRepeat.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    // Runs when the user selects a repeat option.
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        // Updates the visibility of the repeat end-date controls.
                        updateRepeatVisibility();
                    }

                    // Runs when no repeat option is selected.
                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {

                        // Updates the visibility based on the current selection.
                        updateRepeatVisibility();
                    }
                }
        );

        // Opens the event date picker when the date field is selected.
        etEventDate.setOnClickListener(
                view -> selectEventDate()
        );

        // Opens the event time picker when the time field is selected.
        etEventTime.setOnClickListener(
                view -> selectEventTime()
        );

        // Opens the repeat end-date picker when the field is selected.
        etRepeatEndDate.setOnClickListener(
                view -> selectRepeatEndDate()
        );

        // Connects the clear repeat end-date button to the layout.
        Button btnClearRepeatEnd = findViewById(
                R.id.btnClearRepeatEnd
        );

        // Clears the repeat end-date field when the button is selected.
        // Allows the user to remove an optional end date.
        btnClearRepeatEnd.setOnClickListener(
                view -> etRepeatEndDate.setText("")
        );

        // Connects the save event button to the layout.
        Button btnSaveEvent = findViewById(
                R.id.btnSaveEvent
        );

        // Calls saveEvent() to validate and save the event.
        btnSaveEvent.setOnClickListener(
                view -> saveEvent()
        );

        // Connects the delete event button to the layout.
        Button btnDeleteEvent = findViewById(
                R.id.btnDeleteEvent
        );

        // Calls the deletion handler when the delete button is selected.
        btnDeleteEvent.setOnClickListener(
                view -> deletionHandler.deleteEvent(

                        // Passes the ID of the event being deleted.
                        eventId,

                        // Passes the date of the selected occurrence.
                        selectedOccurrenceDate
                )
        );

        // Connects the cancel button to the layout.
        Button btnCancelEvent = findViewById(
                R.id.btnCancelEvent
        );

        // Closes the event form without saving any changes.
        btnCancelEvent.setOnClickListener(
                view -> finish()
        );
    }

    /**
     * Shows the repeat end-date field when a recurring option is selected.
     */
    private void updateRepeatVisibility() {

        // Gets the position of the selected repeat option.
        // Positions greater than zero represent recurring events.
        boolean recurring =
                spRepeat.getSelectedItemPosition() > 0;

        // Displays the repeat end-date controls for recurring events.
        // Hides the controls when the event does not repeat.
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
        // Automatically closes the cursor when the block finishes.
        try (Cursor cursor = databaseHelper.getEvent(
                currentUserId,
                eventId)) {

            // Attempts to move the cursor to the first returned record.
            // Checks whether the selected event was found.
            if (!cursor.moveToFirst()) {

                // Notifies the user that the event could not be found.
                showMessage("Event could not be found.");

                // Closes the event form.
                finish();

                // Stops loading the event information.
                return;
            }

            // Retrieves the event name from the database.
            String name = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Name")
            );

            // Retrieves the saved event date from the database.
            String date = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Date")
            );

            // Retrieves the saved event time from the database.
            String time = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Time")
            );

            // Retrieves the additional event details from the database.
            String details = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Details")
            );

            // Preserves the original event start date for comparison when editing.
            originalEventStartDate = date;

            // Preserves the original event time for comparison when editing.
            originalEventTime = time;

            // Displays the saved event name in the form.
            etEventName.setText(name);

            // Formats the saved date before displaying it in the form.
            etEventDate.setText(
                    RecurrenceCalculator.displayDate(date)
            );

            // Displays the saved event time in the form.
            etEventTime.setText(time);

            // Displays the saved event details in the form.
            etEventDetails.setText(details);

            // Converts the saved time into hour and minute values.
            setSelectedTime(time);
        }

        // Retrieves the recurrence settings associated with the event.
        DatabaseHelper.Recurrence recurrence =
                databaseHelper.getRecurrence(

                        // Identifies the user who owns the event.
                        currentUserId,

                        // Identifies the event being edited.
                        eventId
                );

        // Tracks whether the event was already recurring before any changes were made.
        // A non-null recurrence indicates that the event has saved recurrence settings.
        originallyRecurring = recurrence != null;

        // Shows the notice only when editing an existing recurring event.
        tvRecurringEditNotice.setVisibility(
                originallyRecurring ? View.VISIBLE : View.GONE
        );

        // Checks whether the event has saved recurrence settings.
        if (recurrence == null) {

            // Selects the first repeat option for a non-recurring event.
            spRepeat.setSelection(0);

            // Clears the repeat end-date field.
            etRepeatEndDate.setText("");
        } else {

            // Stores the dropdown position matching the saved repeat frequency.
            // Defaults to the non-recurring option.
            int position = 0;

            // Loops through the available recurring frequencies.
            // Starts at index 1 to skip the non-recurring option.
            for (int i = 1; i < FREQUENCIES.length; i++) {

                // Checks whether the current frequency matches the saved frequency.
                if (FREQUENCIES[i].equals(
                        recurrence.frequency)) {

                    // Stores the position of the matching repeat option.
                    position = i;

                    // Stops searching once a matching frequency is found.
                    break;
                }
            }

            // Selects the saved repeat frequency in the dropdown.
            spRepeat.setSelection(position);

            // Formats and displays the saved repeat end date.
            etRepeatEndDate.setText(
                    RecurrenceCalculator.displayDate(
                            recurrence.endDate
                    )
            );
        }

        // Checks whether the event is recurring and an occurrence was selected.
        if (recurrence != null &&
                selectedOccurrenceDate != null) {

            // Attempts to convert the selected occurrence date into a Date object.
            Date occurrence =
                    RecurrenceCalculator.tryParseDate(
                            selectedOccurrenceDate
                    );

            // Only displays the selected occurrence if its date is valid.
            if (occurrence != null) {

                // Tracks that the user is viewing a recurring occurrence.
                viewingRecurringOccurrence = true;

                // Displays the selected occurrence date in the form.
                // Keeps the original series start date unchanged.
                etEventDate.setText(
                        RecurrenceCalculator.displayDate(
                                selectedOccurrenceDate
                        )
                );
            }
        }

        // Updates the repeat end-date controls using the loaded recurrence settings.
        updateRepeatVisibility();
    }

    /**
     * Converts a saved 12-hour time into 24-hour values for validation.
     * @param time the saved event time.
     */
    private void setSelectedTime(String time) {

        // Resets the selected hour before checking the saved time.
        selectedHour = -1;

        // Resets the selected minute before checking the saved time.
        selectedMinute = -1;

        // Checks whether a saved time was provided.
        if (time == null) {

            // Stops processing when the saved time is missing.
            return;
        }

        // Attempts to separate and convert the saved time.
        try {

            // Removes extra whitespace from the saved time.
            // Separates the hour and minute from the AM or PM value.
            String[] parts = time.trim().split("\\s+");

            // Checks that the saved time contains two parts.
            if (parts.length != 2) {

                // Stops processing if the time format is invalid.
                return;
            }

            // Separates the hour and minute using the colon.
            String[] hourMinute = parts[0].split(":");

            // Checks that both an hour and a minute were provided.
            if (hourMinute.length != 2) {

                // Stops processing if either value is missing.
                return;
            }

            // Converts the saved hour into an integer.
            int hour = Integer.parseInt(hourMinute[0]);

            // Converts the saved minute into an integer.
            int minute = Integer.parseInt(hourMinute[1]);

            // Checks that the hour is between 1 and 12.
            // Checks that the minute is between 0 and 59.
            if (hour < 1 || hour > 12 ||
                    minute < 0 || minute > 59) {

                // Stops processing if either value is outside its valid range.
                return;
            }

            // Converts the AM or PM value to uppercase.
            // Uses Locale.US to maintain consistent capitalization.
            String period =
                    parts[1].toUpperCase(Locale.US);

            // Checks that the saved time includes a valid AM or PM value.
            if (!period.equals("AM") &&
                    !period.equals("PM")) {

                // Stops processing if the period is invalid.
                return;
            }

            // Converts an hour of 12 to 0 before applying the AM or PM value.
            hour %= 12;

            // Checks whether the saved time is in the afternoon or evening.
            if (period.equals("PM")) {

                // Adds 12 hours to convert the PM time into 24-hour format.
                hour += 12;
            }

            // Stores the converted hour for editing and validation.
            selectedHour = hour;

            // Stores the converted minute for editing and validation.
            selectedMinute = minute;

        // Handles errors when the saved time cannot be converted into numbers.
        } catch (NumberFormatException exception) {

            // Resets the selected hour when conversion fails.
            selectedHour = -1;

            // Resets the selected minute when conversion fails.
            selectedMinute = -1;
        }
    }

    /**
     * Opens the event date picker.
     * When editing a recurring occurrence, the picker starts with
     * the original series date so the entire series can be rescheduled.
     */
    private void selectEventDate() {

        // Gets the date currently displayed in the event form.
        String dateToDisplay =
                etEventDate.getText().toString();

        // Checks whether the user is viewing a recurring occurrence.
        // Uses the original series start date if it has not been changed.
        if (viewingRecurringOccurrence &&
                !seriesStartDateChanged &&
                originalEventStartDate != null) {

            // Uses the original series start date instead of the occurrence date.
            dateToDisplay = originalEventStartDate;
        }

        // Opens the event date picker.
        dateTimePicker.showEventDatePicker(

                // Passes the date that should initially be displayed.
                dateToDisplay,

                // Indicates whether the user is creating a new event.
                eventId == -1,

                // Handles the date selected by the user.
                (date, year, month, day) -> {

                    // Displays the selected date in the event form.
                    etEventDate.setText(date);

                    // Checks whether the user is editing a recurring occurrence.
                    if (viewingRecurringOccurrence) {

                        // Tracks that the user selected a series start date.
                        seriesStartDateChanged = true;
                    }
                }
        );
    }

    /**
     * Opens the event time picker.
     */
    private void selectEventTime() {

        // Opens the time picker using the currently selected time.
        dateTimePicker.showEventTimePicker(

                // Passes the currently selected hour.
                selectedHour,

                // Passes the currently selected minute.
                selectedMinute,

                // Handles the time selected by the user.
                (time, hour, minute) -> {

                    // Stores the newly selected hour.
                    selectedHour = hour;

                    // Stores the newly selected minute.
                    selectedMinute = minute;

                    // Displays the selected time in the event form.
                    etEventTime.setText(time);
                }
        );
    }

    /**
     * Opens the optional repeat end-date picker.
     * Prevents selecting an end date before the series start date.
     */
    private void selectRepeatEndDate() {

        // Gets the start date that will be used when saving the event.
        // Uses this date to prevent selecting an earlier repeat end date.
        String seriesStartDate =
                getEffectiveStartDate();

        // Opens the repeat end-date picker.
        dateTimePicker.showRepeatEndDatePicker(

                // Passes the repeat end date currently displayed in the form.
                etRepeatEndDate.getText().toString(),

                // Passes the series start date to limit the available dates.
                seriesStartDate,

                // Displays the selected repeat end date in the form.
                (date, year, month, day) ->
                        etRepeatEndDate.setText(date)
        );
    }

    /**
     * Gets the start date to use when saving the event.
     * Keeps the original series start date unless the user changes it.
     * @return the event start date.
     */
    private String getEffectiveStartDate() {

        // Checks whether the user is viewing a recurring occurrence.
        // Preserves the original series start date if it has not been changed.
        if (viewingRecurringOccurrence &&
                !seriesStartDateChanged &&
                originalEventStartDate != null) {

            // Returns the original start date to avoid moving the series unintentionally.
            return originalEventStartDate;
        }

        // Retrieves the date currently displayed in the event form.
        // Removes unnecessary whitespace before returning the date.
        return etEventDate.getText().toString().trim();
    }

    /**
     * Collects the information entered in the event form.
     * @return an EventFormData object containing the form values
     */
    private EventFormData collectFormData() {

        // Gets the position of the selected repeat option.
        int repeatPosition =
                spRepeat.getSelectedItemPosition();

        // Retrieves the frequency matching the selected dropdown position.
        String frequency = FREQUENCIES[repeatPosition];

        // Collects the event details and recurrence settings into one object.
        return new EventFormData(

                // Retrieves the event name and removes extra whitespace.
                etEventName.getText().toString().trim(),

                // Retrieves the start date that should be used when saving.
                getEffectiveStartDate(),

                // Retrieves the selected event time.
                etEventTime.getText().toString().trim(),

                // Retrieves the additional event details.
                etEventDetails.getText().toString().trim(),

                // Includes the selected repeat frequency.
                frequency,

                // Retrieves the optional repeat end date.
                etRepeatEndDate.getText().toString().trim()
        );
    }

    /**
     * Validates the event information before saving.
     * Uses EventValidator to check the event details and
     * asks for confirmation when rescheduling a recurring series.
     */
    private void saveEvent() {

        // Gets the position of the selected repeat option.
        int repeatPosition =
                spRepeat.getSelectedItemPosition();

        // Checks that the selected position is within the frequency array.
        // Prevents accessing an invalid array position.
        if (repeatPosition < 0 ||
                repeatPosition >= FREQUENCIES.length) {

            // Notifies the user that a valid repeat option must be selected.
            showMessage("Please select a repeat option.");

            // Stops saving until a valid repeat option is selected.
            return;
        }

        // Collects the information entered in the event form.
        EventFormData formData = collectFormData();

        // Checks that the event name, date, and time have been entered.
        if (formData.getName().isEmpty() ||
                formData.getStartDate().isEmpty() ||
                formData.getTime().isEmpty()) {

            // Notifies the user that required event information is missing.
            showMessage(
                    "Please enter the event name, date, and time."
            );

            // Stops saving until the required information is provided.
            return;
        }

        // Checks whether the user is creating a new event.
        // An event ID of -1 indicates that the event does not exist yet.
        boolean isNewEvent = eventId == -1;

        // Validates the event details and checks for changes to a recurring series.
        // Stores the result returned by the event validator.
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

                        // Indicates whether the user is creating a new event.
                        isNewEvent,

                        // Indicates whether the event was originally recurring.
                        originallyRecurring,

                        // Passes the original event start date for comparison.
                        originalEventStartDate,

                        // Passes the original event time for comparison.
                        originalEventTime
                );

        // Checks whether the event information passed validation.
        if (!result.valid) {

            // Displays the error message returned by the validator.
            showMessage(result.errorMessage);

            // Stops saving when the event information is invalid.
            return;
        }

        // Updates the form data with the validated start date.
        formData.setStartDate(result.startDate);

        // Updates the form data with the validated repeat end date.
        formData.setEndDate(result.endDate);

        // Checks whether the changes will reschedule an entire recurring series.
        if (result.reschedulingSeries) {

            // Creates a confirmation dialog before saving the changes.
            new AlertDialog.Builder(this)

                    // Sets the title of the confirmation dialog.
                    .setTitle("Reschedule Recurring Series?")

                    // Explains that the changes will affect the entire recurring series.
                    .setMessage(
                            "Changing the start date will " +
                            "reschedule the entire recurring " +
                            "series, not just the selected " +
                            "occurrence. Continue?"
                    )

                    // Allows the user to cancel without saving the changes.
                    .setNegativeButton("Cancel", null)

                    // Allows the user to confirm the recurring series update.
                    .setPositiveButton(
                            "Update Series",
                            (dialog, which) ->

                                    // Saves the event after the user confirms the changes.
                                    persistEvent(

                                            // Passes the validated event information.
                                            formData,

                                            // Indicates whether an existing event is being updated.
                                            !isNewEvent
                                    )
                    )

                    // Displays the confirmation dialog.
                    .show();

        } else {

            // Saves the event when the recurring series does not need to be rescheduled.
            persistEvent(

                    // Passes the validated event information.
                    formData,

                    // Indicates whether an existing event is being updated.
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
        // Stores the event ID returned by the database helper.
        int savedId =
                databaseHelper.saveEventWithRecurrence(

                        // Identifies the user who owns the event.
                        currentUserId,

                        // Identifies the event being created or updated.
                        eventId,

                        // Passes the validated event name.
                        formData.getName(),

                        // Passes the validated event start date.
                        formData.getStartDate(),

                        // Passes the selected event time.
                        formData.getTime(),

                        // Passes the additional event details.
                        formData.getDetails(),

                        // Passes the selected repeat frequency.
                        formData.getFrequency(),

                        // Passes the validated repeat end date.
                        formData.getEndDate()
                );

        // Checks whether the database helper returned an unsuccessful result.
        if (savedId == -1) {

            // Notifies the user that the event could not be saved.
            showMessage(
                    "Event could not be saved. " +
                    "Check for a duplicate or invalid information."
            );

            // Stops processing when the database operation fails.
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

        // Closes the event form after the event is successfully saved.
        finish();
    }

    /**
     * Displays a short message to the user.
     * @param message the message to display
     */
    private void showMessage(String message) {

        // Creates a Toast message using the supplied message.
        Toast.makeText(

                // Passes the current activity.
                this,

                // Passes the message that should be displayed.
                message,

                // Displays the message for a short amount of time.
                Toast.LENGTH_SHORT

        // Displays the Toast message.
        ).show();
    }

    /**
     * Closes the database helper when the activity is destroyed.
     */
    @Override
    protected void onDestroy() {

        // Checks whether the database helper was initialized.
        if (databaseHelper != null) {

            // Closes the database helper to release its resources.
            databaseHelper.close();
        }

        // Runs the parent activity's cleanup.
        super.onDestroy();
    }
}