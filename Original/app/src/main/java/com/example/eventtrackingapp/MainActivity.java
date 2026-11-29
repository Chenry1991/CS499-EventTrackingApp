package com.example.eventtrackingapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private EditText etUsername;
    private EditText etPassword;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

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

        // Connects the input fields and buttons to the layout.
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnCreateAccount =
                findViewById(R.id.btnCreateAccount);

        // Connects the activity to the database.
        databaseHelper = new DatabaseHelper(this);

        // Checks the username and password when the Login button is selected.
        btnLogin.setOnClickListener(v -> loginUser());

        // Opens the Create Account screen.
        btnCreateAccount.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    CreateAccountActivity.class
            );

            startActivity(intent);
        });
    }

    // Checks the information entered and logs in the user.
    private void loginUser() {

        String username =
                etUsername.getText().toString().trim();

        String password =
                etPassword.getText().toString();

        // Makes sure both fields have been completed.
        if (username.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter your username and password.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Checks if the username and password match the database.
        if (databaseHelper.checkUser(username, password)) {

            Toast.makeText(
                    this,
                    "Login successful.",
                    Toast.LENGTH_SHORT
            ).show();

            SharedPreferences preferences =
                    getSharedPreferences(
                            "AppPreferences",
                            MODE_PRIVATE
                    );

            // Gets the ID of the user who successfully logged in.
            int userId =
                    databaseHelper.getUserId(username);

            // Makes sure the user ID was found.
            if (userId == -1) {

                Toast.makeText(
                        this,
                        "User information could not be found.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            // Saves the current user's information.
            preferences.edit()
                    .putString(
                            "CurrentUsername",
                            username
                    )
                    .putInt(
                            "CurrentUserId",
                            userId
                    )
                    .apply();

            // Checks whether this user has already made
            // an SMS notification choice.
            boolean smsChoiceMade =
                    preferences.getBoolean(
                            "SmsChoiceMade_" + userId,
                            false
                    );

            Intent intent;

            // Opens the SMS screen only if this user
            // has not made a choice yet.
            if (smsChoiceMade) {

                intent = new Intent(
                        MainActivity.this,
                        UpcomingEventsActivity.class
                );

            } else {

                intent = new Intent(
                        MainActivity.this,
                        SmsPermissionActivity.class
                );
            }

            startActivity(intent);

        } else {

            // Shows an error when the login information does not match.
            Toast.makeText(
                    this,
                    "Incorrect username or password.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}