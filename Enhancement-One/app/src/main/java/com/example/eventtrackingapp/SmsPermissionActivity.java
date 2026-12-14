package com.example.eventtrackingapp;

// Imports Manifest to access Android permission names.
import android.Manifest;

// Imports Intent to navigate between activities.
import android.content.Intent;

// Imports SharedPreferences to store user preferences.
import android.content.SharedPreferences;

// Imports PackageManager to check permission results.
import android.content.pm.PackageManager;

// Imports Bundle to access the activity's saved state.
import android.os.Bundle;

// Imports View to control the visibility of screen elements.
import android.view.View;

// Imports Button to handle button selections.
import android.widget.Button;

// Imports TextView to display SMS status messages.
import android.widget.TextView;

// Imports Toast to display messages to the user.
import android.widget.Toast;

// Imports EdgeToEdge to support edge-to-edge screen display.
import androidx.activity.EdgeToEdge;

// Imports NonNull to identify parameters that cannot be null.
import androidx.annotation.NonNull;

// Imports AppCompatActivity to provide activity functionality.
import androidx.appcompat.app.AppCompatActivity;

// Imports ActivityCompat to request Android permissions.
import androidx.core.app.ActivityCompat;

// Imports ContextCompat to check existing Android permissions.
import androidx.core.content.ContextCompat;

// Imports Insets to access the spacing occupied by system bars.
import androidx.core.graphics.Insets;

// Imports ViewCompat to manage window insets.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to retrieve system bar information.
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

    // Stores the text used to display the current SMS status.
    private TextView tvSmsStatus;

    // Stores the button used to enable SMS notifications.
    private Button btnAllowSms;

    // Stores the button used to decline SMS notifications.
    private Button btnDenySms;

    // Stores the button used to continue to the upcoming events screen.
    private Button btnContinue;

    // Stores the ID of the user who is currently logged in.
    // Defaults to -1 until the saved user ID is retrieved.
    private int currentUserId = -1;

    /**
     * Initializes the SMS permission screen, retrieves the current
     * user's account ID, and configures the permission buttons.
     * @param savedInstanceState the previously saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Calls the parent activity's initialization method.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the SMS permission screen.

        // Allows the activity to display content across the screen.
        EdgeToEdge.enable(this);

        // Loads the XML layout for the SMS permission screen.
        setContentView(R.layout.activity_sms_permission);

        // Adjusts screen padding to keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(

                // Identifies the main layout that needs padding adjustments.
                findViewById(R.id.main),

                // Handles changes to the window insets.
                (v, insets) -> {

                    // Retrieves the spacing occupied by the system bars.
                    Insets systemBars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                            );

                    // Applies padding to prevent content from overlapping system bars.
                    v.setPadding(

                            // Applies padding to the left side.
                            systemBars.left,

                            // Applies padding to the top of the screen.
                            systemBars.top,

                            // Applies padding to the right side.
                            systemBars.right,

                            // Applies padding to the bottom of the screen.
                            systemBars.bottom
                    );

                    // Returns the window insets after applying the padding.
                    return insets;
                }
        );

        // Connects the text and buttons to the layout.

        // Connects the text used to display the SMS status.
        tvSmsStatus = findViewById(R.id.tvSmsStatus);

        // Connects the button used to allow SMS notifications.
        btnAllowSms = findViewById(R.id.btnAllowSms);

        // Connects the button used to decline SMS notifications.
        btnDenySms = findViewById(R.id.btnDenySms);

        // Connects the button used to continue to the next screen.
        btnContinue = findViewById(R.id.btnContinue);

        // Retrieves the account ID saved during login.
        SharedPreferences preferences =
                getSharedPreferences(

                        // Identifies the preferences file used by the application.
                        "AppPreferences",

                        // Restricts direct access to the preferences file to this application.
                        MODE_PRIVATE
                );

        // Retrieves the ID of the currently logged-in user.
        currentUserId =
                preferences.getInt(

                        // Identifies the preference containing the saved user ID.
                        "CurrentUserId",

                        // Defaults to -1 if no user ID was saved.
                        -1
                );

        // Verifies that a valid user is logged in.
        if (currentUserId == -1) {

            // Displays a message when the current user's information is missing.
            Toast.makeText(

                    // Provides the current activity context.
                    this,

                    // Provides the error message to display.
                    "User information could not be found.",

                    // Displays the message for a short duration.
                    Toast.LENGTH_SHORT
            ).show();

            // Closes the SMS permission screen.
            finish();

            // Stops initialization because a user ID is required.
            return;
        }

        // Requests permission to send SMS notifications.
        btnAllowSms.setOnClickListener(

                // Calls the permission request method when Allow is selected.
                v -> requestSmsPermission()
        );

        // Continues without SMS notifications.
        btnDenySms.setOnClickListener(

                // Saves the user's SMS preference as disabled.
                v -> showSmsStatus(false)
        );

        // Opens the Upcoming Events screen.
        btnContinue.setOnClickListener(v -> {

            // Creates an Intent to navigate to the upcoming events activity.
            Intent intent =
                    new Intent(

                            // Identifies the current activity.
                            SmsPermissionActivity.this,

                            // Identifies the activity to open.
                            UpcomingEventsActivity.class
                    );

            // Opens the upcoming events screen.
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

        // Checks whether the application already has permission to send SMS messages.
        if (ContextCompat.checkSelfPermission(

                // Provides the current activity context.
                this,

                // Identifies the Android permission required to send SMS messages.
                Manifest.permission.SEND_SMS

        ) == PackageManager.PERMISSION_GRANTED) {

            // Saves the user's SMS preference as enabled.
            showSmsStatus(true);

            // Stops processing because permission has already been granted.
            return;
        }

        // Requests SMS permission from the user when it has not been granted.
        ActivityCompat.requestPermissions(

                // Identifies the activity requesting permission.
                this,

                // Defines the permissions being requested.
                new String[]{

                        // Requests permission to send SMS messages.
                        Manifest.permission.SEND_SMS
                },

                // Identifies this request when Android returns the result.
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

        // Passes the permission results to the parent activity.
        super.onRequestPermissionsResult(

                // Passes the code identifying the permission request.
                requestCode,

                // Passes the requested permissions.
                permissions,

                // Passes the results of the permission request.
                grantResults
        );

        // Checks whether the result belongs to the SMS permission request.
        if (requestCode != SMS_PERMISSION_CODE) {

            // Ignores permission results unrelated to SMS notifications.
            return;
        }

        // Verifies whether the user granted SMS permission.
        // Checks that a result exists before accessing the first result.
        if (grantResults.length > 0 &&
                grantResults[0] ==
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

                        // Identifies the preferences file used by the application.
                        "AppPreferences",

                        // Restricts direct access to the preferences file to this application.
                        MODE_PRIVATE
                );

        // Saves the SMS choice for the current user.
        preferences.edit()

                // Records that the current user has made an SMS permission choice.
                .putBoolean(

                        // Includes the user ID to keep the choice separate for each account.
                        "SmsChoiceMade_" + currentUserId,

                        // Indicates that the user has made a choice.
                        true
                )

                // Records whether the current user has enabled SMS notifications.
                .putBoolean(

                        // Includes the user ID to keep SMS preferences separate for each account.
                        "SmsEnabled_" + currentUserId,

                        // Stores the user's selected SMS preference.
                        enabled
                )

                // Applies the preference changes without waiting for the disk write to complete.
                .apply();

        // Makes the SMS status message visible.
        tvSmsStatus.setVisibility(View.VISIBLE);

        // Makes the Continue button visible after the user makes a choice.
        btnContinue.setVisibility(View.VISIBLE);

        // Checks whether SMS notifications are enabled.
        if (enabled) {

            // Displays the message indicating that SMS notifications are enabled.
            tvSmsStatus.setText(

                    // Retrieves the enabled message from the string resources.
                    R.string.sms_enabled
            );

        } else {

            // Displays the message indicating that SMS notifications are disabled.
            tvSmsStatus.setText(

                    // Retrieves the disabled message from the string resources.
                    R.string.sms_disabled
            );
        }

        // Hides the permission buttons after the user makes a choice.

        // Hides the Allow button and removes its space from the layout.
        btnAllowSms.setVisibility(View.GONE);

        // Hides the Deny button and removes its space from the layout.
        btnDenySms.setVisibility(View.GONE);
    }
}