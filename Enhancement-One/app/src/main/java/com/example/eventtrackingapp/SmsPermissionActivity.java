package com.example.eventtrackingapp;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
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
    private TextView tvSmsStatus;
    private Button btnAllowSms;
    private Button btnDenySms;
    private Button btnContinue;

    // Stores the ID of the user who is currently logged in.
    private int currentUserId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the SMS permission screen.
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sms_permission);

        // Adjusts screen padding to keep content clear of system bars.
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

        // Connects the text and buttons to the layout.
        tvSmsStatus = findViewById(R.id.tvSmsStatus);
        btnAllowSms = findViewById(R.id.btnAllowSms);
        btnDenySms = findViewById(R.id.btnDenySms);
        btnContinue = findViewById(R.id.btnContinue);

        // Retrieves the account ID saved during login.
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

        // Verifies that a valid user is logged in.
        if (currentUserId == -1) {

            Toast.makeText(
                    this,
                    "User information could not be found.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Requests permission to send SMS notifications.
        btnAllowSms.setOnClickListener(
                v -> requestSmsPermission()
        );

        // Continues without SMS notifications.
        btnDenySms.setOnClickListener(
                v -> showSmsStatus(false)
        );

        // Opens the Upcoming Events screen.
        btnContinue.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            SmsPermissionActivity.this,
                            UpcomingEventsActivity.class
                    );

            startActivity(intent);
            finish();
        });
    }

    /**
     * Checks whether SMS permission has already been granted.
     * If permission has not been granted, requests it from the user.
     */
    private void requestSmsPermission() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED) {

            showSmsStatus(true);
            return;
        }

        ActivityCompat.requestPermissions(
                this,
                new String[]{
                        Manifest.permission.SEND_SMS
                },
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

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode != SMS_PERMISSION_CODE) {
            return;
        }

        // Verifies whether the user granted SMS permission.
        if (grantResults.length > 0 &&
                grantResults[0] ==
                        PackageManager.PERMISSION_GRANTED) {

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
                        "AppPreferences",
                        MODE_PRIVATE
                );

        // Saves the SMS choice for the current user.
        preferences.edit()
                .putBoolean(
                        "SmsChoiceMade_" + currentUserId,
                        true
                )
                .putBoolean(
                        "SmsEnabled_" + currentUserId,
                        enabled
                )
                .apply();

        tvSmsStatus.setVisibility(View.VISIBLE);
        btnContinue.setVisibility(View.VISIBLE);

        if (enabled) {

            tvSmsStatus.setText(
                    R.string.sms_enabled
            );

        } else {

            tvSmsStatus.setText(
                    R.string.sms_disabled
            );
        }

        // Hides the permission buttons after the user makes a choice.
        btnAllowSms.setVisibility(View.GONE);
        btnDenySms.setVisibility(View.GONE);
    }
}