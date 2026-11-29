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

/**
 * Handles user login and navigation to the appropriate screen.
 * Stores the authenticated user's information and checks
 * whether the user has already made an SMS permission choice.
 */
public class MainActivity extends AppCompatActivity {

    // Input fields and database connection used for login.
    private EditText etUsername;
    private EditText etPassword;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the login screen.
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Adjusts the screen padding to keep content clear of system bars.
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

        // Connects the username and password fields to the layout.
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnCreateAccount =
                findViewById(R.id.btnCreateAccount);

        // Initializes the database helper for user authentication.
        databaseHelper = new DatabaseHelper(this);

        // Checks the credentials when Login is selected.
        btnLogin.setOnClickListener(v -> loginUser());

        // Opens the account registration screen.
        btnCreateAccount.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    CreateAccountActivity.class
            );

            startActivity(intent);
        });
    }

    /**
     * Validates the entered credentials and logs in the user.
     * Stores the user's account information and directs them
     * to the appropriate screen after successful authentication.
     */
    private void loginUser() {

        // Clear previous validation errors.
        etUsername.setError(null);
        etPassword.setError(null);

        // Retrieves the entered username and password.
        String username =
                etUsername.getText().toString().trim();

        String password =
                etPassword.getText().toString();

        // Validates required username.
        if (username.isEmpty()) {

            etUsername.setError("Username is required.");
            etUsername.requestFocus();
            return;
        }

        // Validates required password.
        if (password.isEmpty()) {

            etPassword.setError("Password is required.");
            etPassword.requestFocus();
            return;
        }

        /*
         * Check the credentials against the database.
         * Username comparison is case-insensitive, while
         * password comparison is case-sensitive.
         */
        boolean validCredentials =
                databaseHelper.checkUser(username, password);

        if (!validCredentials) {

            etPassword.setError(
                    "Incorrect username or password."
            );

            etPassword.requestFocus();
            return;
        }

        // Retrieves the account ID after authentication.
        int userId = databaseHelper.getUserId(username);

        // Stops login if the user's account information cannot be retrieved.
        if (userId == -1) {

            Toast.makeText(
                    this,
                    "User information could not be found.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // Stores the current user's information.
        SharedPreferences preferences =
                getSharedPreferences(
                        "AppPreferences",
                        MODE_PRIVATE
                );

        preferences.edit()
                .putString("CurrentUsername", username)
                .putInt("CurrentUserId", userId)
                .apply();

        /*
         * Check whether this user has already made an SMS permission choice.
         * The account ID keeps this preference separate for each user.
         */
        boolean smsChoiceMade =
                preferences.getBoolean(
                        "SmsChoiceMade_" + userId,
                        false
                );

        // Displays successful login confirmation.
        Toast.makeText(
                this,
                "Login successful.",
                Toast.LENGTH_SHORT
        ).show();

        Intent intent;

        // Routes the user based on their SMS preference.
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

        // Clears the previous activity.
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        startActivity(intent);
    }

    /**
     * Clears the password field whenever the user returns
     * to the login screen.
     */
    @Override
    protected void onResume() {
        super.onResume();

        if (etPassword != null) {
            etPassword.setText("");
        }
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