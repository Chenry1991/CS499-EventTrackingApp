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

public class SmsPermissionActivity extends AppCompatActivity {

    private static final int SMS_PERMISSION_CODE = 100;

    private TextView tvSmsStatus;
    private Button btnAllowSms;
    private Button btnDenySms;
    private Button btnContinue;

    // Stores the ID of the user who is currently logged in.
    private int currentUserId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sms_permission);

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

    // Checks if SMS permission has already been granted or requests permission.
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

    // Handles the user's response to the SMS permission request.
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

        if (grantResults.length > 0 &&
                grantResults[0] ==
                        PackageManager.PERMISSION_GRANTED) {

            showSmsStatus(true);

        } else {

            showSmsStatus(false);
        }
    }

    // Shows whether SMS notifications are enabled or disabled.
    private void showSmsStatus(boolean enabled) {

        // Gets the saved application preferences.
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