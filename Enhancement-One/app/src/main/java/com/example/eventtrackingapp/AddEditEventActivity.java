package com.example.eventtrackingapp;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Date;
import java.util.Locale;

/**
 * Handles creating and editing events, including recurring events.
 * Uses separate classes for form data, validation, date and time
 * selection, and event deletion.
 */
public class AddEditEventActivity extends AppCompatActivity {

    // Keeps the frequency options in the same order as the repeat dropdown.
    private static final String[] FREQUENCIES = {
            null, "DAILY", "WEEKLY", "MONTHLY"
    };

    // Form fields for entering event information.
    private EditText etEventName;
    private EditText etEventDate;
    private EditText etEventTime;
    private EditText etEventDetails;
    private EditText etRepeatEndDate;

    // Controls for selecting and displaying recurrence settings.
    private Spinner spRepeat;
    private LinearLayout repeatEndContainer;
    private TextView tvRecurringEditNotice;

    // Helper classes for database access, date selection, and event deletion.
    private DatabaseHelper databaseHelper;
    private EventDateTimePicker dateTimePicker;
    private EventDeletionHandler deletionHandler;

    // IDs used to identify the current user and selected event.
    private int currentUserId = -1;
    private int eventId = -1;

    // Tracks the selected occurrence and original event information.
    private String selectedOccurrenceDate;
    private String originalEventStartDate;
    private String originalEventTime;

    // Tracks whether the event is recurring and if the series start date has changed.
    private boolean originallyRecurring = false;
    private boolean viewingRecurringOccurrence = false;
    private boolean seriesStartDateChanged = false;

    // Stores the selected event time for validation and editing.
    private int selectedHour = -1;
    private int selectedMinute = -1;

    /**
     * Sets up the event form when the activity opens.
     * Loads the current user, initializes the form controls,
     * and determines whether to create or edit an event.
     * @param savedInstanceState the saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sets up the activity layout and adjusts it for the system bars.
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_edit_event);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Connects the form controls and sets up the database and date picker.
        initializeViews();

        databaseHelper = new DatabaseHelper(this);
        dateTimePicker = new EventDateTimePicker(this);

        // Gets the logged-in user's ID from the saved app preferences.
        SharedPreferences preferences = getSharedPreferences(
                "AppPreferences",
                MODE_PRIVATE
        );

        currentUserId = preferences.getInt(
                "CurrentUserId",
                -1
        );

        // Closes the activity if the logged-in user's information is missing.
        if (currentUserId == -1) {
            showMessage("User information could not be found.");
            finish();
            return;
        }

        // Sets up the handler for deleting events or individual recurring occurrences.
        deletionHandler = new EventDeletionHandler(
                this,
                databaseHelper,
                currentUserId,
                new EventDeletionHandler.DeletionCallback() {
                    @Override
                    public void showMessage(String message) {
                        AddEditEventActivity.this.showMessage(message);
                    }

                    @Override
                    public void onDeletionComplete() {
                        finish();
                    }
                }
        );

        // Gets the event ID and selected occurrence date from the previous screen.
        eventId = getIntent().getIntExtra("Event_ID", -1);

        selectedOccurrenceDate = getIntent().getStringExtra(
                "Occurrence_Date"
        );

        configureListeners();

        // Loads the event if editing, or hides the delete button for a new event.
        if (eventId != -1) {
            findViewById(R.id.btnDeleteEvent)
                    .setVisibility(View.VISIBLE);

            loadEvent();
        } else {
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
        etEventName = findViewById(R.id.etEventName);
        etEventDate = findViewById(R.id.etEventDate);
        etEventTime = findViewById(R.id.etEventTime);
        etEventDetails = findViewById(R.id.etEventDetails);
        etRepeatEndDate = findViewById(R.id.etRepeatEndDate);

        // Connects the controls used to manage recurring events.
        spRepeat = findViewById(R.id.spRepeat);
        tvRecurringEditNotice = findViewById(R.id.tvRecurringEditNotice);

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
                        updateRepeatVisibility();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                        updateRepeatVisibility();
                    }
                }
        );

        // Opens the date and time pickers when the user selects a field.
        etEventDate.setOnClickListener(
                view -> selectEventDate()
        );

        etEventTime.setOnClickListener(
                view -> selectEventTime()
        );

        etRepeatEndDate.setOnClickListener(
                view -> selectRepeatEndDate()
        );

        // Allows the user to clear the repeat end date if they no longer want one.
        Button btnClearRepeatEnd = findViewById(
                R.id.btnClearRepeatEnd
        );

        btnClearRepeatEnd.setOnClickListener(
                view -> etRepeatEndDate.setText("")
        );

        // Validates and saves the event when the user selects Save.
        Button btnSaveEvent = findViewById(
                R.id.btnSaveEvent
        );

        btnSaveEvent.setOnClickListener(
                view -> saveEvent()
        );

        // Passes the event ID and selected occurrence to the deletion handler.
        Button btnDeleteEvent = findViewById(
                R.id.btnDeleteEvent
        );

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
        try (Cursor cursor = databaseHelper.getEvent(
                currentUserId,
                eventId)) {

            // Closes the activity if the selected event cannot be found.
            if (!cursor.moveToFirst()) {
                showMessage("Event could not be found.");
                finish();
                return;
            }

            // Reads the event name, date, time, and details from the database.
            String name = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Name")
            );

            String date = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Date")
            );

            String time = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Time")
            );

            String details = cursor.getString(
                    cursor.getColumnIndexOrThrow("Event_Details")
            );

            // Keeps the original date and time to check for changes when editing.
            originalEventStartDate = date;
            originalEventTime = time;

            // Displays the saved event information in the form.
            etEventName.setText(name);

            etEventDate.setText(
                    RecurrenceCalculator.displayDate(date)
            );

            etEventTime.setText(time);
            etEventDetails.setText(details);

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
            spRepeat.setSelection(0);
            etRepeatEndDate.setText("");
        } else {

            // Finds the dropdown option that matches the saved repeat frequency.
            int position = 0;

            for (int i = 1; i < FREQUENCIES.length; i++) {
                if (FREQUENCIES[i].equals(
                        recurrence.frequency)) {
                    position = i;
                    break;
                }
            }

            // Selects the saved repeat frequency and displays its end date.
            spRepeat.setSelection(position);

            etRepeatEndDate.setText(
                    RecurrenceCalculator.displayDate(
                            recurrence.endDate
                    )
            );
        }

        // Displays the selected occurrence without changing the original series start date.
        if (recurrence != null &&
                selectedOccurrenceDate != null) {

            Date occurrence =
                    RecurrenceCalculator.tryParseDate(
                            selectedOccurrenceDate
                    );

            // Only displays the selected occurrence if its date is valid.
            if (occurrence != null) {
                viewingRecurringOccurrence = true;

                etEventDate.setText(
                        RecurrenceCalculator.displayDate(
                                selectedOccurrenceDate
                        )
                );
            }
        }

        updateRepeatVisibility();
    }

    /**
     * Converts a saved 12-hour time into 24-hour values for validation.
     * @param time the saved event time.
     */
    private void setSelectedTime(String time) {

        // Resets the selected time before checking the saved time.
        selectedHour = -1;
        selectedMinute = -1;

        if (time == null) {
            return;
        }

        // Splits the saved time into its hour, minute, and AM/PM values.
        try {
            String[] parts = time.trim().split("\\s+");

            if (parts.length != 2) {
                return;
            }

            String[] hourMinute = parts[0].split(":");

            if (hourMinute.length != 2) {
                return;
            }

            // Checks that the saved hour and minute are within a valid range.
            int hour = Integer.parseInt(hourMinute[0]);
            int minute = Integer.parseInt(hourMinute[1]);

            if (hour < 1 || hour > 12 ||
                    minute < 0 || minute > 59) {
                return;
            }

            // Checks that the saved time includes a valid AM or PM value.
            String period =
                    parts[1].toUpperCase(Locale.US);

            if (!period.equals("AM") &&
                    !period.equals("PM")) {
                return;
            }

            // Converts the saved 12-hour time into 24-hour time.
            hour %= 12;

            if (period.equals("PM")) {
                hour += 12;
            }

            // Stores the converted hour and minute for editing and validation.
            selectedHour = hour;
            selectedMinute = minute;

        // Resets the time values if the saved time cannot be converted into numbers.
        } catch (NumberFormatException exception) {
            selectedHour = -1;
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

            dateToDisplay = originalEventStartDate;
        }

        dateTimePicker.showEventDatePicker(
                dateToDisplay,
                eventId == -1,
                (date, year, month, day) -> {

                    etEventDate.setText(date);

                    // Tracks when the user selects a new start date for a recurring series.
                    if (viewingRecurringOccurrence) {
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
                selectedHour,
                selectedMinute,
                (time, hour, minute) -> {

                    selectedHour = hour;
                    selectedMinute = minute;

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
                etRepeatEndDate.getText().toString(),
                seriesStartDate,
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

        // Keeps the original series start date when editing an occurrence unless it was changed.
        if (viewingRecurringOccurrence &&
                !seriesStartDateChanged &&
                originalEventStartDate != null) {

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

        String frequency = FREQUENCIES[repeatPosition];

        // Collects the event details and recurrence settings into one object.
        return new EventFormData(
                etEventName.getText().toString().trim(),
                getEffectiveStartDate(),
                etEventTime.getText().toString().trim(),
                etEventDetails.getText().toString().trim(),
                frequency,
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

            showMessage("Please select a repeat option.");
            return;
        }

        // Collects the information entered in the event form.
        EventFormData formData = collectFormData();

        // Checks that the required event information has been entered.
        if (formData.getName().isEmpty() ||
                formData.getStartDate().isEmpty() ||
                formData.getTime().isEmpty()) {

            showMessage(
                    "Please enter the event name, date, and time."
            );
            return;
        }

        // Checks whether the user is creating a new event or editing an existing one.
        boolean isNewEvent = eventId == -1;

        // Validates the event details and checks for changes to a recurring series.
        EventValidator.ValidationResult result =
                EventValidator.validate(
                        formData.getName(),
                        formData.getStartDate(),
                        selectedHour,
                        selectedMinute,
                        formData.getFrequency(),
                        formData.getEndDate(),
                        isNewEvent,
                        originallyRecurring,
                        originalEventStartDate,
                        originalEventTime
                );

        // Displays an error message and stops saving if the event information is invalid.
        if (!result.valid) {
            showMessage(result.errorMessage);
            return;
        }

        // Uses the validated dates instead of the dates displayed in the form.
        formData.setStartDate(result.startDate);
        formData.setEndDate(result.endDate);

        // Asks for confirmation before rescheduling an entire recurring series.
        if (result.reschedulingSeries) {

            new AlertDialog.Builder(this)
                    .setTitle("Reschedule Recurring Series?")
                    .setMessage(
                            "Changing the start date will " +
                            "reschedule the entire recurring " +
                            "series, not just the selected " +
                            "occurrence. Continue?"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton(
                            "Update Series",
                            (dialog, which) ->
                                    persistEvent(
                                            formData,
                                            !isNewEvent
                                    )
                    )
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
                        currentUserId,
                        eventId,
                        formData.getName(),
                        formData.getStartDate(),
                        formData.getTime(),
                        formData.getDetails(),
                        formData.getFrequency(),
                        formData.getEndDate()
                );

        // Displays an error message and stops if the event could not be saved.
        if (savedId == -1) {

            showMessage(
                    "Event could not be saved. " +
                    "Check for a duplicate or invalid information."
            );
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

        finish();
    }

    /**
     * Displays a short message to the user.
     * @param message the message to display
     */
    private void showMessage(String message) {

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

        if (databaseHelper != null) {
            databaseHelper.close();
        }

        super.onDestroy();
    }
}