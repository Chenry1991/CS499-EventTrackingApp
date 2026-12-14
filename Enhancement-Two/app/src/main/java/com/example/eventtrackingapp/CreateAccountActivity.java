package com.example.eventtrackingapp;

// Imports Bundle to access the saved activity state.
import android.os.Bundle;

// Imports Button to access the registration buttons.
import android.widget.Button;

// Imports EditText to access the registration fields.
import android.widget.EditText;

// Imports Toast to display messages to the user.
import android.widget.Toast;

// Imports EdgeToEdge to enable edge-to-edge display.
import androidx.activity.EdgeToEdge;

// Imports AlertDialog to display the account creation confirmation.
import androidx.appcompat.app.AlertDialog;

// Imports AppCompatActivity as the base class for the activity.
import androidx.appcompat.app.AppCompatActivity;

// Imports Insets to access system bar spacing.
import androidx.core.graphics.Insets;

// Imports ViewCompat to adjust the activity layout.
import androidx.core.view.ViewCompat;

// Imports WindowInsetsCompat to access system bar information.
import androidx.core.view.WindowInsetsCompat;

/**
 * Handles creating new user accounts.
 * Collects registration information, validates user input,
 * and saves new accounts to the database.
 */
public class CreateAccountActivity extends AppCompatActivity {

    // Form fields for entering new account information.

    // Stores the field used to enter the new username.
    private EditText etNewUsername;

    // Stores the field used to enter the new password.
    private EditText etNewPassword;

    // Stores the field used to confirm the new password.
    private EditText etConfirmPassword;

    // Stores the field used to enter the user's phone number.
    private EditText etPhoneNumber;

    // Handles database access for creating new user accounts.
    private DatabaseHelper databaseHelper;

    /**
     * Sets up the account registration form when the activity opens.
     * Initializes the form fields, database helper, and buttons
     * used to create or cancel a new account.
     * @param savedInstanceState the saved activity state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Runs the parent activity's initialization.
        super.onCreate(savedInstanceState);

        // Sets up the activity layout and adjusts it for the system bars.
        EdgeToEdge.enable(this);

        // Loads the account registration layout.
        setContentView(R.layout.activity_create_account);

        // Adjusts the screen padding to keep content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.createAccountLayout),
                (v, insets) -> {

                    // Gets the space occupied by the system bars.
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    // Applies padding to each side of the layout.
                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    // Returns the insets after adjusting the layout.
                    return insets;
                }
        );

        // Connects the registration fields to the layout.

        // Connects the username field to the layout.
        etNewUsername = findViewById(R.id.etNewUsername);

        // Connects the password field to the layout.
        etNewPassword = findViewById(R.id.etNewPassword);

        // Connects the password confirmation field to the layout.
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        // Connects the phone number field to the layout.
        etPhoneNumber = findViewById(R.id.etPhoneNumber);

        // Connects the registration buttons to the layout.

        // Connects the submit account button to the layout.
        Button btnSubmitAccount =
                findViewById(R.id.btnSubmitAccount);

        // Connects the cancel account button to the layout.
        Button btnCancelAccount =
                findViewById(R.id.btnCancelAccount);

        // Initializes the database helper for account creation.
        databaseHelper = new DatabaseHelper(this);

        // Calls the account creation method when the Submit button is selected.
        btnSubmitAccount.setOnClickListener(
                v -> createAccount()
        );

        // Closes the registration screen without creating an account.
        btnCancelAccount.setOnClickListener(
                v -> finish()
        );
    }

    /**
     * Validates the registration information before
     * attempting to create an account.
     */
    private void createAccount() {

        // Clears previous validation messages before checking the form.
        clearErrors();

        // Gets the information entered in the registration form.

        // Gets the username and removes extra whitespace.
        String username = etNewUsername.getText()
                .toString().trim();

        // Gets the password entered by the user.
        // Preserves any whitespace entered as part of the password.
        String password = etNewPassword.getText()
                .toString();

        // Gets the password entered in the confirmation field.
        String confirmPassword = etConfirmPassword.getText()
                .toString();

        // Gets the phone number and removes extra whitespace.
        String phoneNumber = etPhoneNumber.getText()
                .toString().trim();

        // Checks that all required registration fields have been completed.

        // Checks whether the username field is empty.
        if (username.isEmpty()) {

            // Displays an error on the username field.
            showFieldError(
                    etNewUsername,
                    "Username is required."
            );

            // Stops account creation until a username is entered.
            return;
        }

        // Checks whether the password field is empty.
        if (password.isEmpty()) {

            // Displays an error on the password field.
            showFieldError(
                    etNewPassword,
                    "Password is required."
            );

            // Stops account creation until a password is entered.
            return;
        }

        // Checks whether the password confirmation field is empty.
        if (confirmPassword.isEmpty()) {

            // Asks the user to confirm their password.
            showFieldError(
                    etConfirmPassword,
                    "Please confirm your password."
            );

            // Stops account creation until the password is confirmed.
            return;
        }

        // Checks whether the phone number field is empty.
        if (phoneNumber.isEmpty()) {

            // Displays an error on the phone number field.
            showFieldError(
                    etPhoneNumber,
                    "Phone number is required."
            );

            // Stops account creation until a phone number is entered.
            return;
        }

        // Checks that the username meets the minimum length requirement.
        if (username.length() < 5) {

            // Informs the user of the minimum username length.
            showFieldError(
                    etNewUsername,
                    "Username must be at least 5 characters."
            );

            // Stops account creation if the username is too short.
            return;
        }

        // Checks that the password meets the minimum length requirement.
        if (password.length() < 8) {

            // Informs the user of the minimum password length.
            showFieldError(
                    etNewPassword,
                    "Password must be at least 8 characters."
            );

            // Stops account creation if the password is too short.
            return;
        }

        // Checks that the password contains a letter, number, and special character.
        // Rejects the password if any of these requirements are not met.
        if (!password.matches(".*[A-Za-z].*") ||
                !password.matches(".*[0-9].*") ||
                !password.matches(".*[^A-Za-z0-9].*")) {

            // Displays the password requirements to the user.
            showFieldError(
                    etNewPassword,
                    "Password must contain a letter, " +
                    "number, and special character."
            );

            // Stops account creation until the password meets the requirements.
            return;
        }

        // Checks that the password and confirmation password match.
        if (!password.equals(confirmPassword)) {

            // Displays an error on the password confirmation field.
            showFieldError(
                    etConfirmPassword,
                    "Passwords do not match."
            );

            // Stops account creation if the passwords do not match.
            return;
        }

        // Allows for standard phone number formatting and rejects letters.
        // Allows numbers, parentheses, hyphens, spaces, and periods.
        if (!phoneNumber.matches(
                "[0-9()\\- .]+")) {

            // Informs the user that the phone number contains invalid characters.
            showFieldError(
                    etPhoneNumber,
                    "Phone number contains invalid characters."
            );

            // Stops account creation until the phone number is corrected.
            return;
        }

        // Removes formatting characters so only the phone number digits remain.
        // Allows phone numbers to be stored in a consistent format.
        String cleanPhoneNumber =
                phoneNumber.replaceAll("[^0-9]", "");

        // Checks that the phone number contains exactly 10 digits.
        if (cleanPhoneNumber.length() != 10) {

            // Informs the user of the required phone number length.
            showFieldError(
                    etPhoneNumber,
                    "Enter a valid 10-digit U.S. phone number."
            );

            // Stops account creation if the phone number is not 10 digits.
            return;
        }

        // Checks whether the username is already in use.
        if (databaseHelper.usernameExists(username)) {

            // Asks the user to select a different username.
            showFieldError(
                    etNewUsername,
                    "Username already exists. Choose another."
            );

            // Stops account creation to prevent a duplicate username.
            return;
        }

        // Saves the new account information to the database.
        // Stores whether the account was successfully created.
        boolean userAdded = databaseHelper.addUser(

                // Passes the validated username.
                username,

                // Passes the validated password.
                password,

                // Passes the phone number without formatting characters.
                cleanPhoneNumber
        );

        // Shows a confirmation message if the account was created successfully.
        if (userAdded) {

            // Displays the account creation confirmation dialog.
            showAccountCreatedDialog();

        // Displays an error message if the account could not be created.
        } else {

            // Creates a Toast message to notify the user of the failed attempt.
            Toast.makeText(

                    // Passes the current activity.
                    this,

                    // Defines the message displayed to the user.
                    "Account could not be created. Please try again.",

                    // Displays the message for a longer amount of time.
                    Toast.LENGTH_LONG

            // Displays the Toast message.
            ).show();
        }
    }

    /**
     * Clears previous validation messages.
     */
    private void clearErrors() {

        // Clears any previous error on the username field.
        etNewUsername.setError(null);

        // Clears any previous error on the password field.
        etNewPassword.setError(null);

        // Clears any previous error on the password confirmation field.
        etConfirmPassword.setError(null);

        // Clears any previous error on the phone number field.
        etPhoneNumber.setError(null);
    }

    /**
     * Displays an error on the relevant input field.
     * @param field the input field containing invalid information
     * @param message the error message to display
     */
    private void showFieldError(
            EditText field,
            String message) {

        // Displays the error message on the supplied input field.
        field.setError(message);

        // Moves focus to the field so the user can correct the information.
        field.requestFocus();
    }

    /**
     * Confirms successful registration before
     * returning to the login screen.
     */
    private void showAccountCreatedDialog() {

        // Displays a confirmation dialog after the account is created.
        new AlertDialog.Builder(this)

                // Sets the title of the confirmation dialog.
                .setTitle("Account Created Successfully")

                // Informs the user that the account has been created.
                .setMessage(
                        "Your account has been created. " +
                        "You can now log in."
                )

                // Prevents the user from canceling the dialog.
                .setCancelable(false)

                // Adds a button for the user to acknowledge the message.
                .setPositiveButton(
                        "OK",

                        // Closes the registration screen and returns to the previous screen.
                        (dialog, which) -> finish()
                )

                // Displays the confirmation dialog.
                .show();
    }

    /**
     * Closes the database helper when the activity is destroyed.
     */
    @Override
    protected void onDestroy() {

        // Checks whether the database helper was initialized.
        if (databaseHelper != null) {

            // Closes the database helper to release its resources.
            databaseHelper.close();
        }

        // Runs the parent activity's cleanup.
        super.onDestroy();
    }
}