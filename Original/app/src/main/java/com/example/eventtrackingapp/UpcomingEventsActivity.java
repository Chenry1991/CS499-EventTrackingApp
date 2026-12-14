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

import java.util.Calendar;
import java.util.Locale;

public class UpcomingEventsActivity extends AppCompatActivity {

    private LinearLayout eventListContainer;
    private TextView tvNoEvents;
    private DatabaseHelper databaseHelper;

    // Stores the ID of the user who is currently logged in.
    private int currentUserId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_upcoming_events);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars =
                            insets.getInsets(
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

        // Connects the buttons and event list to the layout.
        Button btnAddEvent = findViewById(R.id.btnAddEvent);
        Button btnLogout = findViewById(R.id.btnLogout);
        eventListContainer = findViewById(R.id.eventListContainer);
        tvNoEvents = findViewById(R.id.tvNoEvents);

        // Connects the activity to the database.
        databaseHelper = new DatabaseHelper(this);

        // Gets the ID of the user who is currently logged in.
        SharedPreferences preferences =
                getSharedPreferences(
                        "AppPreferences",
                        MODE_PRIVATE
                );

        currentUserId =
                preferences.getInt(
                        "CurrentUserId",
                        -1
                );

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

        // Opens the Add Event screen.
        btnAddEvent.setOnClickListener(v -> {

            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    AddEditEventActivity.class
            );

            startActivity(intent);
        });

        // Returns the user to the login screen.
        btnLogout.setOnClickListener(v -> {

            // Clears the current user's login information.
            preferences.edit()
                    .remove("CurrentUsername")
                    .remove("CurrentUserId")
                    .apply();

            Intent intent = new Intent(
                    UpcomingEventsActivity.this,
                    MainActivity.class
            );

            // Clears the previous screens so the user cannot return after logging out.
            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });
    }

    // Refreshes the event list when the user returns to this screen.
    @Override
    protected void onResume() {
        super.onResume();

        displayEvents();

        // Checks if any events scheduled for today need an SMS reminder.
        checkTodaysReminders();
    }

    // Gets the saved events for the current user and displays them.
    private void displayEvents() {

        // Clears the current event rows before displaying the saved events.
        eventListContainer.removeAllViews();

        // Gets only the events belonging to the logged-in user.
        Cursor cursor =
                databaseHelper.getAllEvents(
                        currentUserId
                );

        // Shows a message if there are no saved events.
        if (cursor.getCount() == 0) {

            tvNoEvents.setVisibility(View.VISIBLE);
            eventListContainer.addView(tvNoEvents);

            cursor.close();
            return;
        }

        // Hides the no events message when saved events are available.
        tvNoEvents.setVisibility(View.GONE);

        // Displays each saved event.
        while (cursor.moveToNext()) {

            int idIndex =
                    cursor.getColumnIndex("Event_ID");

            int nameIndex =
                    cursor.getColumnIndex("Event_Name");

            int dateIndex =
                    cursor.getColumnIndex("Event_Date");

            int timeIndex =
                    cursor.getColumnIndex("Event_Time");

            int eventId =
                    cursor.getInt(idIndex);

            String eventName =
                    cursor.getString(nameIndex);

            String eventDate =
                    cursor.getString(dateIndex);

            String eventTime =
                    cursor.getString(timeIndex);

            // Creates a card for the event.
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

            // Creates the row that holds the event information.
            LinearLayout eventRow =
                    new LinearLayout(this);

            eventRow.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            eventRow.setGravity(
                    Gravity.CENTER_VERTICAL
            );

            eventRow.setPadding(
                    dpToPx(12),
                    dpToPx(6),
                    dpToPx(12),
                    dpToPx(6)
            );

            // Displays the event name.
            TextView tvEventName =
                    new TextView(this);

            tvEventName.setText(eventName);
            tvEventName.setTextColor(0xFF212121);
            tvEventName.setTextSize(14);

            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            2.0f
                    );

            tvEventName.setLayoutParams(nameParams);

            // Displays the event date.
            TextView tvEventDate =
                    new TextView(this);

            tvEventDate.setText(eventDate);
            tvEventDate.setTextColor(0xFF212121);
            tvEventDate.setTextSize(13);

            LinearLayout.LayoutParams dateParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1.5f
                    );

            tvEventDate.setLayoutParams(dateParams);

            // Displays the event time.
            TextView tvEventTime =
                    new TextView(this);

            tvEventTime.setText(eventTime);
            tvEventTime.setTextColor(0xFF212121);
            tvEventTime.setTextSize(13);

            LinearLayout.LayoutParams timeParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1.3f
                    );

            tvEventTime.setLayoutParams(timeParams);

            // Creates the Edit/Delete button for the event.
            MaterialButton btnEditDelete =
                    new MaterialButton(this);

            btnEditDelete.setText(
                    R.string.edit_delete
            );

            btnEditDelete.setTextSize(11);
            btnEditDelete.setAllCaps(false);
            btnEditDelete.setSingleLine(true);
            btnEditDelete.setTextColor(0xFFFFFFFF);

            btnEditDelete.setBackgroundTintList(
                    ColorStateList.valueOf(0xFF6750A4)
            );

            // Makes the button rounded.
            btnEditDelete.setCornerRadius(
                    dpToPx(21)
            );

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

            btnEditDelete.setLayoutParams(
                    buttonParams
            );

            // Opens the selected event for editing or deleting.
            btnEditDelete.setOnClickListener(v -> {

                Intent intent = new Intent(
                        UpcomingEventsActivity.this,
                        AddEditEventActivity.class
                );

                intent.putExtra(
                        "Event_ID",
                        eventId
                );

                startActivity(intent);
            });

            // Adds the event information to the row.
            eventRow.addView(tvEventName);
            eventRow.addView(tvEventDate);
            eventRow.addView(tvEventTime);
            eventRow.addView(btnEditDelete);

            // Adds the row to the card and the card to the event list.
            eventCard.addView(eventRow);
            eventListContainer.addView(eventCard);
        }

        cursor.close();
    }

    // Checks for events scheduled for today and sends SMS reminders.
    private void checkTodaysReminders() {

        SharedPreferences preferences =
                getSharedPreferences(
                        "AppPreferences",
                        MODE_PRIVATE
                );

        // Checks whether SMS reminders are enabled for this user.
        boolean smsEnabled =
                preferences.getBoolean(
                        "SmsEnabled_" + currentUserId,
                        false
                );

        // Stops if the user chose not to use SMS reminders.
        if (!smsEnabled) {
            return;
        }

        // Stops if SMS permission was not granted.
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Gets the username of the current user.
        String username =
                preferences.getString(
                        "CurrentUsername",
                        ""
                );

        if (username.isEmpty()) {
            return;
        }

        // Gets the user's saved phone number.
        String phoneNumber =
                databaseHelper.getPhoneNumber(username);

        if (phoneNumber == null ||
                phoneNumber.isEmpty()) {
            return;
        }

        // Gets today's date in the same format used by the events.
        Calendar today =
                Calendar.getInstance();

        String todayDate =
                String.format(
                        Locale.US,
                        "%02d/%02d/%04d",
                        today.get(Calendar.MONTH) + 1,
                        today.get(Calendar.DAY_OF_MONTH),
                        today.get(Calendar.YEAR)
                );

        // Gets only events belonging to the current user.
        Cursor cursor =
                databaseHelper.getAllEvents(
                        currentUserId
                );

        // Checks each of the user's events.
        while (cursor.moveToNext()) {

            int idIndex =
                    cursor.getColumnIndex("Event_ID");

            int nameIndex =
                    cursor.getColumnIndex("Event_Name");

            int dateIndex =
                    cursor.getColumnIndex("Event_Date");

            int timeIndex =
                    cursor.getColumnIndex("Event_Time");

            int eventId =
                    cursor.getInt(idIndex);

            String eventName =
                    cursor.getString(nameIndex);

            String eventDate =
                    cursor.getString(dateIndex);

            String eventTime =
                    cursor.getString(timeIndex);

            // Checks if the event is scheduled for today.
            if (eventDate.equals(todayDate)) {

                String reminderKey =
                        "ReminderSent_" +
                                eventId +
                                "_" +
                                todayDate;

                boolean reminderSent =
                        preferences.getBoolean(
                                reminderKey,
                                false
                        );

                // Sends the reminder only once for the event.
                if (!reminderSent) {

                    sendSmsReminder(
                            phoneNumber,
                            eventName,
                            eventTime
                    );

                    preferences.edit()
                            .putBoolean(
                                    reminderKey,
                                    true
                            )
                            .apply();
                }
            }
        }

        cursor.close();
    }

    // Sends an SMS reminder for an event.
    private void sendSmsReminder(
            String phoneNumber,
            String eventName,
            String eventTime) {

        String message =
                "Event Tracker Reminder: " +
                        eventName +
                        " is scheduled for " +
                        eventTime +
                        " today.";

        SmsManager smsManager =
                getSystemService(
                        SmsManager.class
                );

        if (smsManager != null) {

            smsManager.sendTextMessage(
                    phoneNumber,
                    null,
                    message,
                    null,
                    null
            );
        }
    }

    // Converts dp values so sizes display correctly on different screens.
    private int dpToPx(int dp) {

        return (int) (
                dp *
                        getResources()
                                .getDisplayMetrics()
                                .density
        );
    }
}