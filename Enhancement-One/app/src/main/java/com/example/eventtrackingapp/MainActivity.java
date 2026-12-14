package com.example.eventtrackingapp;

// Imports Intent to navigate between activities.
import android.content.Intent;

// Imports SharedPreferences to store user information and preferences.
import android.content.SharedPreferences;

// Imports Bundle to access the activity's saved state.
import android.os.Bundle;

// Imports Button to handle button selections.
import android.widget.Button;

// Imports EditText to retrieve information entered by the user.
import android.widget.EditText;

// Imports Toast to display messages to the user.
import android.widget.Toast;

// Imports EdgeToEdge to support edge-to-edge screen display.
import androidx.activity.EdgeToEdge;

// Imports AppCompatActivity to provide activity functionality.
import androidx.appcompat.app.AppCompatActivity;

// Imports Insets to access the spacing occupied by system bars.
import androidx.core.graphics.Insets;

// Imports ViewCompat to manage window insets.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to retrieve system bar information.
import androidx.core.view.WindowInsetsCompat;

/**
 * Handles user login and navigation to the appropriate screen.
 * Stores the authenticated user's information and checks
 * whether the user has already made an SMS permission choice.
 */
public class MainActivity extends AppCompatActivity {

    // Input fields and database connection used for login.

    // Stores the field used to enter the username.
    private EditText etUsername;

    // Stores the field used to enter the password.
    private EditText etPassword;

    // Provides access to the database for user authentication.
    private DatabaseHelper databaseHelper;

    /**
     * Initializes the login screen, connects the layout elements,
     * and configures the login and account creation buttons.
     * @param savedInstanceState the previously saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Calls the parent activity's initialization method.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the login screen.

        // Allows the activity to display content across the screen.
        EdgeToEdge.enable(this);

        // Loads the XML layout for the login screen.
        setContentView(R.layout.activity_main);

        // Adjusts the screen padding to keep content clear of system bars.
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

        // Connects the username and password fields to the layout.

        // Connects the username input field.
        etUsername = findViewById(R.id.etUsername);

        // Connects the password input field.
        etPassword = findViewById(R.id.etPassword);

        // Connects the Login button to the layout.
        Button btnLogin = findViewById(R.id.btnLogin);

        // Connects the Create Account button to the layout.
        Button btnCreateAccount =
                findViewById(R.id.btnCreateAccount);

        // Initializes the database helper for user authentication.
        databaseHelper = new DatabaseHelper(this);

        // Checks the credentials when Login is selected.
        btnLogin.setOnClickListener(v -> loginUser());

        // Opens the account registration screen.
        btnCreateAccount.setOnClickListener(v -> {

            // Creates an Intent to navigate to the account creation activity.
            Intent intent = new Intent(

                    // Identifies the current activity.
                    MainActivity.this,

                    // Identifies the activity to open.
                    CreateAccountActivity.class
            );

            // Opens the account creation screen.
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

        // Removes any previous username error message.
        etUsername.setError(null);

        // Removes any previous password error message.
        etPassword.setError(null);

        // Retrieves the entered username and password.

        // Retrieves the username and removes leading and trailing spaces.
        String username =
                etUsername.getText().toString().trim();

        // Retrieves the password exactly as entered by the user.
        String password =
                etPassword.getText().toString();

        // Validates required username.
        if (username.isEmpty()) {

            // Displays an error when the username is missing.
            etUsername.setError("Username is required.");

            // Moves the input focus to the username field.
            etUsername.requestFocus();

            // Stops login until a username is provided.
            return;
        }

        // Validates required password.
        if (password.isEmpty()) {

            // Displays an error when the password is missing.
            etPassword.setError("Password is required.");

            // Moves the input focus to the password field.
            etPassword.requestFocus();

            // Stops login until a password is provided.
            return;
        }

        /*
         * Check the credentials against the database.
         * Username comparison is case-insensitive, while
         * password comparison is case-sensitive.
         */
        boolean validCredentials =
                databaseHelper.checkUser(username, password);

        // Checks whether the entered credentials failed authentication.
        if (!validCredentials) {

            // Displays a general error without identifying which credential is incorrect.
            etPassword.setError(
                    "Incorrect username or password."
            );

            // Moves the input focus to the password field.
            etPassword.requestFocus();

            // Stops login when the credentials are incorrect.
            return;
        }

        // Retrieves the account ID after authentication.
        int userId = databaseHelper.getUserId(username);

        // Stops login if the user's account information cannot be retrieved.
        if (userId == -1) {

            // Displays a message when the authenticated user's ID cannot be found.
            Toast.makeText(

                    // Provides the current activity context.
                    this,

                    // Provides the message to display.
                    "User information could not be found.",

                    // Displays the message for a longer duration.
                    Toast.LENGTH_LONG
            ).show();

            // Prevents login from continuing without a valid user ID.
            return;
        }

        // Stores the current user's information.
        SharedPreferences preferences =
                getSharedPreferences(

                        // Identifies the preferences file used by the application.
                        "AppPreferences",

                        // Restricts direct access to the preferences file to this application.
                        MODE_PRIVATE
                );

        // Opens the preferences editor to store the authenticated user's information.
        preferences.edit()

                // Stores the username of the authenticated user.
                .putString("CurrentUsername", username)

                // Stores the account ID used to identify the current user's events.
                .putInt("CurrentUserId", userId)

                // Applies the changes without waiting for the disk write to complete.
                .apply();

        /*
         * Check whether this user has already made an SMS permission choice.
         * The account ID keeps this preference separate for each user.
         */
        boolean smsChoiceMade =
                preferences.getBoolean(

                        // Uses the account ID to retrieve the correct user's preference.
                        "SmsChoiceMade_" + userId,

                        // Defaults to false if no previous choice has been recorded.
                        false
                );

        // Displays successful login confirmation.
        Toast.makeText(

                // Provides the current activity context.
                this,

                // Notifies the user that authentication was successful.
                "Login successful.",

                // Displays the message for a short duration.
                Toast.LENGTH_SHORT
        ).show();

        // Declares the Intent used to open the next activity.
        Intent intent;

        // Routes the user based on their SMS preference.
        if (smsChoiceMade) {

            // Opens the upcoming events screen if the user has already made an SMS choice.
            intent = new Intent(

                    // Identifies the current login activity.
                    MainActivity.this,

                    // Identifies the upcoming events activity.
                    UpcomingEventsActivity.class
            );

        } else {

            // Opens the SMS permission screen if the user has not made a choice.
            intent = new Intent(

                    // Identifies the current login activity.
                    MainActivity.this,

                    // Identifies the SMS permission activity.
                    SmsPermissionActivity.class
            );
        }

        // Removes activities above the destination if it already exists in the activity stack.
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        // Opens the appropriate screen after successful login.
        startActivity(intent);
    }

    /**
     * Clears the password field whenever the user returns
     * to the login screen.
     */
    @Override
    protected void onResume() {

        // Calls the parent activity's resume method.
        super.onResume();

        // Checks whether the password input field has been initialized.
        if (etPassword != null) {

            // Clears the previously entered password for security.
            etPassword.setText("");
        }
    }

    /**
     * Closes the database helper when the activity is destroyed.
     */
    @Override
    protected void onDestroy() {

        // Checks whether the database helper has been initialized.
        if (databaseHelper != null) {

            // Closes the database helper to release database resources.
            databaseHelper.close();
        }

        // Calls the parent activity's cleanup method.
        super.onDestroy();
    }
}