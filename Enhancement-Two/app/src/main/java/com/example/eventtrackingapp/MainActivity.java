package com.example.eventtrackingapp;

// Imports Intent to navigate between activities.
import android.content.Intent;

// Imports SharedPreferences to store user information and preferences.
import android.content.SharedPreferences;

// Imports Bundle to access the saved activity state.
import android.os.Bundle;

// Imports Button to handle user selections.
import android.widget.Button;

// Imports EditText to retrieve user input.
import android.widget.EditText;

// Imports Toast to display messages to the user.
import android.widget.Toast;

// Imports EdgeToEdge to support edge-to-edge display.
import androidx.activity.EdgeToEdge;

// Imports AppCompatActivity to support Android activity functionality.
import androidx.appcompat.app.AppCompatActivity;

// Imports Insets to retrieve system bar spacing.
import androidx.core.graphics.Insets;

// Imports ViewCompat to adjust the layout for system bars.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to access system bar information.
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

    // Stores the database helper used to authenticate users.
    private DatabaseHelper databaseHelper;

    /**
     * Initializes the login screen, connects the layout elements,
     * and configures the login and account creation buttons.
     * @param savedInstanceState the previously saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Initializes the activity using the parent class.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display and loads the login screen.

        // Allows the layout to extend to the edges of the screen.
        EdgeToEdge.enable(this);

        // Loads the XML layout associated with the login screen.
        setContentView(R.layout.activity_main);

        // Adjusts the screen padding to keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(

                // Retrieves the main layout of the login screen.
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

        // Connects the username and password fields to the layout.

        // Retrieves the username input field.
        etUsername = findViewById(R.id.etUsername);

        // Retrieves the password input field.
        etPassword = findViewById(R.id.etPassword);

        // Retrieves the login button from the layout.
        Button btnLogin = findViewById(R.id.btnLogin);

        // Retrieves the account creation button from the layout.
        Button btnCreateAccount =
                findViewById(R.id.btnCreateAccount);

        // Initializes the database helper for user authentication.
        databaseHelper = new DatabaseHelper(this);

        // Checks the credentials when Login is selected.
        btnLogin.setOnClickListener(v -> loginUser());

        // Opens the account registration screen.
        btnCreateAccount.setOnClickListener(v -> {

            // Creates an intent to navigate to the account creation screen.
            Intent intent = new Intent(

                    // Identifies the current activity.
                    MainActivity.this,

                    // Identifies the activity to open.
                    CreateAccountActivity.class
            );

            // Opens the account creation activity.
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

        // Removes any previous username error.
        etUsername.setError(null);

        // Removes any previous password error.
        etPassword.setError(null);

        // Retrieves the entered username and password.

        // Converts the username input into a string.
        // Removes leading and trailing whitespace.
        String username =
                etUsername.getText().toString().trim();

        // Converts the password input into a string.
        // Preserves the password exactly as entered.
        String password =
                etPassword.getText().toString();

        // Validates required username.
        if (username.isEmpty()) {

            // Displays an error when the username is missing.
            etUsername.setError("Username is required.");

            // Moves focus to the username field.
            etUsername.requestFocus();

            // Stops login until a username is provided.
            return;
        }

        // Validates required password.
        if (password.isEmpty()) {

            // Displays an error when the password is missing.
            etPassword.setError("Password is required.");

            // Moves focus to the password field.
            etPassword.requestFocus();

            // Stops login until a password is provided.
            return;
        }

        /*
         * Check the credentials against the database.
         * Username comparison is case-insensitive, while
         * password comparison is case-sensitive.
         */

        // Stores whether the entered credentials match a saved account.
        boolean validCredentials =
                databaseHelper.checkUser(username, password);

        // Checks whether authentication failed.
        if (!validCredentials) {

            // Displays a general error without identifying which credential is incorrect.
            etPassword.setError(
                    "Incorrect username or password."
            );

            // Moves focus to the password field.
            etPassword.requestFocus();

            // Stops login because the credentials are invalid.
            return;
        }

        // Retrieves the account ID after authentication.
        // Uses the ID to associate application data with the correct user.
        int userId = databaseHelper.getUserId(username);

        // Stops login if the user's account information cannot be retrieved.
        if (userId == -1) {

            // Displays a message explaining that the account information is missing.
            Toast.makeText(

                    // Uses the current activity to display the message.
                    this,

                    // Defines the message displayed to the user.
                    "User information could not be found.",

                    // Displays the message for a longer duration.
                    Toast.LENGTH_LONG
            ).show();

            // Stops login because a valid account ID is required.
            return;
        }

        // Stores the current user's information.
        SharedPreferences preferences =
                getSharedPreferences(

                        // Identifies the application's preferences file.
                        "AppPreferences",

                        // Restricts access to the preferences file to the application.
                        MODE_PRIVATE
                );

        // Opens the preferences editor to save the user's information.
        preferences.edit()

                // Stores the username of the authenticated user.
                .putString("CurrentUsername", username)

                // Stores the account ID of the authenticated user.
                .putInt("CurrentUserId", userId)

                // Applies the changes and saves them to disk asynchronously.
                .apply();

        /*
         * Check whether this user has already made an SMS permission choice.
         * The account ID keeps this preference separate for each user.
         */

        // Stores whether the current user has made an SMS permission choice.
        boolean smsChoiceMade =
                preferences.getBoolean(

                        // Uses the account ID to retrieve the user's specific preference.
                        "SmsChoiceMade_" + userId,

                        // Defaults to false when no preference has been saved.
                        false
                );

        // Displays successful login confirmation.
        Toast.makeText(

                // Uses the current activity to display the message.
                this,

                // Defines the successful login message.
                "Login successful.",

                // Displays the message for a short duration.
                Toast.LENGTH_SHORT
        ).show();

        // Declares the intent used to navigate after login.
        Intent intent;

        // Routes the user based on their SMS preference.
        if (smsChoiceMade) {

            // Opens the event list when the user has already made an SMS choice.
            intent = new Intent(

                    // Identifies the current activity.
                    MainActivity.this,

                    // Identifies the upcoming events activity.
                    UpcomingEventsActivity.class
            );

        } else {

            // Opens the SMS permission screen when no choice has been made.
            intent = new Intent(

                    // Identifies the current activity.
                    MainActivity.this,

                    // Identifies the SMS permission activity.
                    SmsPermissionActivity.class
            );
        }

        // Removes activities above the destination if it is already in the activity stack.
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        // Opens the appropriate activity after successful login.
        startActivity(intent);
    }

    /**
     * Clears the password field whenever the user returns
     * to the login screen.
     */
    @Override
    protected void onResume() {

        // Calls the parent class when the activity resumes.
        super.onResume();

        // Checks that the password field has been initialized.
        if (etPassword != null) {

            // Clears the previously entered password.
            // Prevents the password from remaining in the login field.
            etPassword.setText("");
        }
    }

    /**
     * Closes the database helper when the activity is destroyed.
     */
    @Override
    protected void onDestroy() {

        // Checks that the database helper has been initialized.
        if (databaseHelper != null) {

            // Closes the database helper to release database resources.
            databaseHelper.close();
        }

        // Calls the parent class to complete activity destruction.
        super.onDestroy();
    }
}