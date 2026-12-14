package com.example.eventtrackingapp;

// Imports Manifest to access Android permission names.
import android.Manifest;

// Imports Intent to navigate between activities.
import android.content.Intent;

// Imports SharedPreferences to store user preferences.
import android.content.SharedPreferences;

// Imports PackageManager to check permission results.
import android.content.pm.PackageManager;

// Imports Bundle to access the saved activity state.
import android.os.Bundle;

// Imports View to control the visibility of screen elements.
import android.view.View;

// Imports Button to handle user selections.
import android.widget.Button;

// Imports TextView to display SMS notification status.
import android.widget.TextView;

// Imports Toast to display messages to the user.
import android.widget.Toast;

// Imports EdgeToEdge to support edge-to-edge display.
import androidx.activity.EdgeToEdge;

// Imports NonNull to identify parameters that cannot be null.
import androidx.annotation.NonNull;

// Imports AppCompatActivity to support Android activity functionality.
import androidx.appcompat.app.AppCompatActivity;

// Imports ActivityCompat to request permissions.
import androidx.core.app.ActivityCompat;

// Imports ContextCompat to check existing permissions.
import androidx.core.content.ContextCompat;

// Imports Insets to retrieve system bar spacing.
import androidx.core.graphics.Insets;

// Imports ViewCompat to adjust the layout for system bars.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to access system bar information.
import androidx.core.view.WindowInsetsCompat;

/**
 * Handles the user's choice to enable or disable SMS notifications.
 * Requests SMS permission, saves the user's preference, and
 * directs the user to the upcoming events screen.
 */
public class SmsPermissionActivity extends AppCompatActivity {

    // Identifies the SMS permission request when the result is returned.
    private static final int SMS_PERMISSION_CODE = 100;

    // Screen elements used to display status and handle user choices.

    // Stores the text used to display the SMS notification status.
    private TextView tvSmsStatus;

    // Stores the button used to enable SMS notifications.
    private Button btnAllowSms;

    // Stores the button used to decline SMS notifications.
    private Button btnDenySms;

    // Stores the button used to continue to the event list.
    private Button btnContinue;

    // Stores the ID of the user who is currently logged in.
    // Defaults to -1 until a valid account ID is retrieved.
    private int currentUserId = -1;

    /**
     * Initializes the SMS permission screen, retrieves the current
     * user's account ID, and configures the permission buttons.
     * @param savedInstanceState the previously saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Initializes the activity using the parent class.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the SMS permission screen.

        // Allows the layout to extend to the edges of the screen.
        EdgeToEdge.enable(this);

        // Loads the XML layout associated with the SMS permission screen.
        setContentView(R.layout.activity_sms_permission);

        // Adjusts screen padding to keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(

                // Retrieves the main layout of the screen.
                findViewById(R.id.main),

                // Handles changes to the system bar spacing.
                (v, insets) -> {

                    // Retrieves the space occupied by the system bars.
                    Insets systemBars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                            );

                    // Applies padding to prevent content from overlapping system bars.
                    v.setPadding(

                            // Sets the left padding.
                            systemBars.left,

                            // Sets the top padding.
                            systemBars.top,

                            // Sets the right padding.
                            systemBars.right,

                            // Sets the bottom padding.
                            systemBars.bottom
                    );

                    // Returns the insets for further processing.
                    return insets;
                }
        );

        // Connects the text and buttons to the layout.

        // Retrieves the text used to display the SMS status.
        tvSmsStatus = findViewById(R.id.tvSmsStatus);

        // Retrieves the button used to allow SMS notifications.
        btnAllowSms = findViewById(R.id.btnAllowSms);

        // Retrieves the button used to decline SMS notifications.
        btnDenySms = findViewById(R.id.btnDenySms);

        // Retrieves the button used to continue to the event list.
        btnContinue = findViewById(R.id.btnContinue);

        // Retrieves the account ID saved during login.
        SharedPreferences preferences =
                getSharedPreferences(

                        // Identifies the application's preferences file.
                        "AppPreferences",

                        // Restricts access to the preferences file to the application.
                        MODE_PRIVATE
                );

        // Retrieves the ID of the currently authenticated user.
        currentUserId =
                preferences.getInt(

                        // Identifies the preference containing the account ID.
                        "CurrentUserId",

                        // Returns -1 if no account ID has been saved.
                        -1
                );

        // Verifies that a valid user is logged in.
        if (currentUserId == -1) {

            // Displays an error when the account information is missing.
            Toast.makeText(

                    // Uses the current activity to display the message.
                    this,

                    // Defines the message displayed to the user.
                    "User information could not be found.",

                    // Displays the message for a short duration.
                    Toast.LENGTH_SHORT
            ).show();

            // Closes the SMS permission screen.
            finish();

            // Stops initialization because a valid account ID is required.
            return;
        }

        // Requests permission to send SMS notifications.
        btnAllowSms.setOnClickListener(

                // Calls the method that checks and requests SMS permission.
                v -> requestSmsPermission()
        );

        // Continues without SMS notifications.
        btnDenySms.setOnClickListener(

                // Saves the user's preference as disabled.
                v -> showSmsStatus(false)
        );

        // Opens the Upcoming Events screen.
        btnContinue.setOnClickListener(v -> {

            // Creates an intent to navigate to the event list.
            Intent intent =
                    new Intent(

                            // Identifies the current activity.
                            SmsPermissionActivity.this,

                            // Identifies the activity to open.
                            UpcomingEventsActivity.class
                    );

            // Opens the upcoming events activity.
            startActivity(intent);

            // Closes the SMS permission screen after navigation.
            finish();
        });
    }

    /**
     * Checks whether SMS permission has already been granted.
     * If permission has not been granted, requests it from the user.
     */
    private void requestSmsPermission() {

        // Checks whether the application already has SMS permission.
        if (ContextCompat.checkSelfPermission(

                // Uses the current activity to check permission.
                this,

                // Identifies the permission required to send SMS messages.
                Manifest.permission.SEND_SMS

        // Compares the permission result with Android's granted status.
        ) == PackageManager.PERMISSION_GRANTED) {

            // Saves the user's SMS preference as enabled.
            showSmsStatus(true);

            // Stops the method because permission has already been granted.
            return;
        }

        // Requests SMS permission when it has not already been granted.
        ActivityCompat.requestPermissions(

                // Uses the current activity to display the permission request.
                this,

                // Creates an array containing the requested permissions.
                new String[]{

                        // Requests permission to send SMS messages.
                        Manifest.permission.SEND_SMS
                },

                // Associates the request with the SMS permission code.
                SMS_PERMISSION_CODE
        );
    }

    /**
     * Handles the result of the SMS permission request.
     * Updates the saved SMS preference based on the user's response.
     * @param requestCode identifies the permission request
     * @param permissions the requested permissions
     * @param grantResults the results of the permission request
     */
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        // Passes the permission results to the parent class.
        super.onRequestPermissionsResult(

                // Passes the code identifying the permission request.
                requestCode,

                // Passes the array of requested permissions.
                permissions,

                // Passes the array containing the permission results.
                grantResults
        );

        // Checks whether the result belongs to the SMS permission request.
        if (requestCode != SMS_PERMISSION_CODE) {

            // Ignores results associated with other permission requests.
            return;
        }

        // Verifies whether the user granted SMS permission.
        // Checks that the results array contains at least one value.
        if (grantResults.length > 0 &&

                // Retrieves the result of the requested SMS permission.
                grantResults[0] ==

                        // Checks whether permission was granted.
                        PackageManager.PERMISSION_GRANTED) {

            // Saves the user's SMS preference as enabled.
            showSmsStatus(true);

        } else {

            // Saves the user's choice as disabled if permission was not granted.
            showSmsStatus(false);
        }
    }

    /**
     * Saves the user's SMS preference and updates the screen.
     * Displays the appropriate status message and allows the user
     * to continue to the upcoming events screen.
     * @param enabled whether SMS notifications are enabled
     */
    private void showSmsStatus(boolean enabled) {

        // Retrieves the saved application preferences.
        SharedPreferences preferences =
                getSharedPreferences(

                        // Identifies the application's preferences file.
                        "AppPreferences",

                        // Restricts access to the preferences file to the application.
                        MODE_PRIVATE
                );

        // Saves the SMS choice for the current user.
        // Opens the preferences editor to store the user's selection.
        preferences.edit()

                // Records that the user has made an SMS permission choice.
                .putBoolean(

                        // Includes the account ID to keep the preference user-specific.
                        "SmsChoiceMade_" + currentUserId,

                        // Indicates that the user has completed the permission selection.
                        true
                )

                // Stores whether the user has enabled SMS notifications.
                .putBoolean(

                        // Includes the account ID to keep the SMS setting user-specific.
                        "SmsEnabled_" + currentUserId,

                        // Stores the user's selected notification setting.
                        enabled
                )

                // Applies the preference changes and saves them asynchronously.
                .apply();

        // Makes the SMS status message visible.
        tvSmsStatus.setVisibility(View.VISIBLE);

        // Makes the Continue button visible.
        // Allows the user to proceed regardless of their SMS preference.
        btnContinue.setVisibility(View.VISIBLE);

        // Checks whether SMS notifications were enabled.
        if (enabled) {

            // Displays the message confirming that SMS notifications are enabled.
            tvSmsStatus.setText(

                    // Retrieves the enabled message from the string resources.
                    R.string.sms_enabled
            );

        } else {

            // Displays the message confirming that SMS notifications are disabled.
            tvSmsStatus.setText(

                    // Retrieves the disabled message from the string resources.
                    R.string.sms_disabled
            );
        }

        // Hides the permission buttons after the user makes a choice.

        // Removes the Allow SMS button from the layout.
        btnAllowSms.setVisibility(View.GONE);

        // Removes the Deny SMS button from the layout.
        btnDenySms.setVisibility(View.GONE);
    }
}