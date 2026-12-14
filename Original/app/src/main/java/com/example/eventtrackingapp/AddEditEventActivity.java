package com.example.eventtrackingapp;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.Locale;

public class AddEditEventActivity extends AppCompatActivity {

    private EditText etEventName;
    private EditText etEventDate;
    private EditText etEventTime;
    private EditText etEventDetails;
    private DatabaseHelper databaseHelper;
    private Button btnDeleteEvent;

    // Stores the ID of the current user.
    private int currentUserId = -1;

    // Stores the ID of the event being edited.
    private int eventId = -1;

    // Stores the date and time selected by the user.
    private int selectedYear = -1;
    private int selectedMonth = -1;
    private int selectedDay = -1;
    private int selectedHour = -1;
    private int selectedMinute = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_edit_event);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars =
                    insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });

        // Connects the input fields and buttons to the layout.
        etEventName = findViewById(R.id.etEventName);
        etEventDate = findViewById(R.id.etEventDate);
        etEventTime = findViewById(R.id.etEventTime);
        etEventDetails = findViewById(R.id.etEventDetails);

        Button btnSaveEvent = findViewById(R.id.btnSaveEvent);
        btnDeleteEvent = findViewById(R.id.btnDeleteEvent);
        Button btnCancelEvent = findViewById(R.id.btnCancelEvent);

        // Connects the activity to the database.
        databaseHelper = new DatabaseHelper(this);

        // Gets the ID of the user who is currently logged in.
        SharedPreferences preferences =
                getSharedPreferences("AppPreferences", MODE_PRIVATE);

        currentUserId = preferences.getInt("CurrentUserId", -1);

        // Makes sure a valid user is logged in.
        if (currentUserId == -1) {

            Toast.makeText(
                    this,
                    "User information could not be found.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Checks if an existing event was selected.
        eventId = getIntent().getIntExtra("Event_ID", -1);

        if (eventId != -1) {

            loadEvent();
            btnDeleteEvent.setVisibility(View.VISIBLE);

        } else {

            btnDeleteEvent.setVisibility(View.GONE);
        }

        // Opens the date picker when the Event Date field is selected.
        etEventDate.setOnClickListener(v -> showDatePicker());

        // Opens the time picker when the Event Time field is selected.
        etEventTime.setOnClickListener(v -> showTimePicker());

        // Saves the event when the Save button is selected.
        btnSaveEvent.setOnClickListener(v -> saveEvent());

        // Deletes the selected event.
        btnDeleteEvent.setOnClickListener(v -> deleteEvent());

        // Returns to the Upcoming Events screen without saving.
        btnCancelEvent.setOnClickListener(v -> finish());
    }

    // Loads an existing event belonging to the current user.
    private void loadEvent() {

        Cursor cursor = databaseHelper.getEvent(currentUserId, eventId);

        if (cursor.moveToFirst()) {

            int nameIndex = cursor.getColumnIndex("Event_Name");
            int dateIndex = cursor.getColumnIndex("Event_Date");
            int timeIndex = cursor.getColumnIndex("Event_Time");
            int detailsIndex = cursor.getColumnIndex("Event_Details");

            String name = cursor.getString(nameIndex);
            String date = cursor.getString(dateIndex);
            String time = cursor.getString(timeIndex);
            String details = cursor.getString(detailsIndex);

            etEventName.setText(name);
            etEventDate.setText(date);
            etEventTime.setText(time);
            etEventDetails.setText(details);

            // Stores the existing date and time for editing.
            setSelectedDate(date);
            setSelectedTime(time);
        }

        cursor.close();
    }

    // Stores the existing event date.
    private void setSelectedDate(String date) {

        String[] dateParts = date.split("/");

        if (dateParts.length == 3) {

            selectedMonth = Integer.parseInt(dateParts[0]) - 1;
            selectedDay = Integer.parseInt(dateParts[1]);
            selectedYear = Integer.parseInt(dateParts[2]);
        }
    }

    // Stores the existing event time.
    private void setSelectedTime(String time) {

        String[] timeParts = time.split(" ");

        if (timeParts.length == 2) {

            String[] hourMinute = timeParts[0].split(":");

            int hour = Integer.parseInt(hourMinute[0]);
            selectedMinute = Integer.parseInt(hourMinute[1]);

            if (timeParts[1].equals("PM") && hour != 12) {
                hour += 12;
            }

            if (timeParts[1].equals("AM") && hour == 12) {
                hour = 0;
            }

            selectedHour = hour;
        }
    }

    // Opens a calendar so the user can select the event date.
    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        int year;
        int month;
        int day;

        // Uses the current event date when editing.
        if (selectedYear != -1) {

            year = selectedYear;
            month = selectedMonth;
            day = selectedDay;

        } else {

            year = calendar.get(Calendar.YEAR);
            month = calendar.get(Calendar.MONTH);
            day = calendar.get(Calendar.DAY_OF_MONTH);
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, yearSelected, monthSelected, daySelected) -> {

                    selectedYear = yearSelected;
                    selectedMonth = monthSelected;
                    selectedDay = daySelected;

                    // Displays the selected date.
                    String date = String.format(
                            Locale.US,
                            "%02d/%02d/%04d",
                            selectedMonth + 1,
                            selectedDay,
                            selectedYear
                    );

                    etEventDate.setText(date);
                },
                year,
                month,
                day
        );

        // Prevents the user from selecting a date before today.
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());

        datePickerDialog.show();
    }

    // Opens a clock so the user can select the event time.
    private void showTimePicker() {

        Calendar calendar = Calendar.getInstance();

        int hour;
        int minute;

        // Uses the current event time when editing.
        if (selectedHour != -1) {

            hour = selectedHour;
            minute = selectedMinute;

        } else {

            hour = calendar.get(Calendar.HOUR_OF_DAY);
            minute = calendar.get(Calendar.MINUTE);
        }

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourSelected, minuteSelected) -> {

                    selectedHour = hourSelected;
                    selectedMinute = minuteSelected;

                    String amPm;
                    int displayHour = selectedHour;

                    // Determines whether the time is AM or PM.
                    if (selectedHour >= 12) {
                        amPm = "PM";
                    } else {
                        amPm = "AM";
                    }

                    // Converts 24-hour time to 12-hour time.
                    if (displayHour == 0) {

                        displayHour = 12;

                    } else if (displayHour > 12) {

                        displayHour -= 12;
                    }

                    // Displays the selected time.
                    String time = String.format(
                            Locale.US,
                            "%d:%02d %s",
                            displayHour,
                            selectedMinute,
                            amPm
                    );

                    etEventTime.setText(time);
                },
                hour,
                minute,
                false
        );

        timePickerDialog.show();
    }

    // Checks the information entered and saves the event.
    private void saveEvent() {

        String name = etEventName.getText().toString().trim();
        String date = etEventDate.getText().toString().trim();
        String time = etEventTime.getText().toString().trim();
        String details = etEventDetails.getText().toString().trim();

        // Makes sure the required fields are completed.
        if (name.isEmpty() || date.isEmpty() || time.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter the event name, date, and time.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Makes sure a date and time were selected.
        if (selectedYear == -1 || selectedHour == -1) {

            Toast.makeText(
                    this,
                    "Please select the event date and time.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Stores the selected event date and time.
        Calendar eventDateTime = Calendar.getInstance();

        eventDateTime.set(
                selectedYear,
                selectedMonth,
                selectedDay,
                selectedHour,
                selectedMinute,
                0
        );

        eventDateTime.set(Calendar.MILLISECOND, 0);

        // Prevents an event from being saved in the past.
        if (eventDateTime.before(Calendar.getInstance())) {

            Toast.makeText(
                    this,
                    "Event date and time cannot be in the past.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Checks for duplicate events belonging to this user.
        if (eventId == -1) {

            if (databaseHelper.eventExists(
                    currentUserId,
                    name,
                    date,
                    time)) {

                Toast.makeText(
                        this,
                        "This event has already been added.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

        } else {

            if (databaseHelper.eventExistsForEdit(
                    currentUserId,
                    eventId,
                    name,
                    date,
                    time)) {

                Toast.makeText(
                        this,
                        "This event has already been added.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }
        }

        // Adds a new event or updates an existing event.
        if (eventId == -1) {

            boolean eventAdded = databaseHelper.addEvent(
                    currentUserId,
                    name,
                    date,
                    time,
                    details
            );

            if (eventAdded) {

                Toast.makeText(
                        this,
                        "Event saved successfully.",
                        Toast.LENGTH_SHORT
                ).show();

                finish();

            } else {

                Toast.makeText(
                        this,
                        "Event could not be saved.",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } else {

            boolean eventUpdated = databaseHelper.updateEvent(
                    currentUserId,
                    eventId,
                    name,
                    date,
                    time,
                    details
            );

            if (eventUpdated) {

                Toast.makeText(
                        this,
                        "Event updated successfully.",
                        Toast.LENGTH_SHORT
                ).show();

                finish();

            } else {

                Toast.makeText(
                        this,
                        "Event could not be updated.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    // Asks the user to confirm before deleting the event.
    private void deleteEvent() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Event?")
                .setMessage("Are you sure you want to delete this event?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    // Deletes only the current user's event.
                    boolean eventDeleted =
                            databaseHelper.deleteEvent(currentUserId, eventId);

                    if (eventDeleted) {

                        Toast.makeText(
                                this,
                                "Event deleted successfully.",
                                Toast.LENGTH_SHORT
                        ).show();

                        finish();

                    } else {

                        Toast.makeText(
                                this,
                                "Event could not be deleted.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .show();
    }
}