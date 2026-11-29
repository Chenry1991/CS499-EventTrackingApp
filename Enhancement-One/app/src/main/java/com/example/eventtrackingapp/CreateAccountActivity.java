package com.example.eventtrackingapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
/**
 * Handles creating new user accounts.
 * Collects registration information, validates user input,
 * and saves new accounts to the database.
 */
public class CreateAccountActivity extends AppCompatActivity {

    // Form fields for entering new account information.
    private EditText etNewUsername;
    private EditText etNewPassword;
    private EditText etConfirmPassword;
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
        super.onCreate(savedInstanceState);

        // Sets up the activity layout and adjusts it for the system bars.
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_account);

        // Adjusts the screen padding to keep content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.createAccountLayout),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(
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

        // Connects the registration fields to the layout.
        etNewUsername = findViewById(R.id.etNewUsername);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        etPhoneNumber = findViewById(R.id.etPhoneNumber);

        // Connects the registration buttons to the layout.
        Button btnSubmitAccount =
                findViewById(R.id.btnSubmitAccount);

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
        String username = etNewUsername.getText()
                .toString().trim();

        String password = etNewPassword.getText()
                .toString();

        String confirmPassword = etConfirmPassword.getText()
                .toString();

        String phoneNumber = etPhoneNumber.getText()
                .toString().trim();

        // Checks that all required registration fields have been completed.
        if (username.isEmpty()) {
            showFieldError(
                    etNewUsername,
                    "Username is required."
            );
            return;
        }

        if (password.isEmpty()) {
            showFieldError(
                    etNewPassword,
                    "Password is required."
            );
            return;
        }

        if (confirmPassword.isEmpty()) {
            showFieldError(
                    etConfirmPassword,
                    "Please confirm your password."
            );
            return;
        }

        if (phoneNumber.isEmpty()) {
            showFieldError(
                    etPhoneNumber,
                    "Phone number is required."
            );
            return;
        }

        // Checks that the username meets the minimum length requirement.
        if (username.length() < 5) {
            showFieldError(
                    etNewUsername,
                    "Username must be at least 5 characters."
            );
            return;
        }

        // Checks that the password meets the minimum length requirement.
        if (password.length() < 8) {
            showFieldError(
                    etNewPassword,
                    "Password must be at least 8 characters."
            );
            return;
        }

        // Checks that the password contains a letter, number, and special character.
        if (!password.matches(".*[A-Za-z].*") ||
                !password.matches(".*[0-9].*") ||
                !password.matches(".*[^A-Za-z0-9].*")) {

            showFieldError(
                    etNewPassword,
                    "Password must contain a letter, " +
                    "number, and special character."
            );
            return;
        }

        // Checks that the password and confirmation password match.
        if (!password.equals(confirmPassword)) {
            showFieldError(
                    etConfirmPassword,
                    "Passwords do not match."
            );
            return;
        }

        // Allows for standard phone number formatting and rejects letters.
        if (!phoneNumber.matches(
                "[0-9()\\- .]+")) {

            showFieldError(
                    etPhoneNumber,
                    "Phone number contains invalid characters."
            );
            return;
        }

        // Removes formatting characters so only the phone number digits remain.
        String cleanPhoneNumber =
                phoneNumber.replaceAll("[^0-9]", "");

        // Checks that the phone number contains exactly 10 digits.
        if (cleanPhoneNumber.length() != 10) {
            showFieldError(
                    etPhoneNumber,
                    "Enter a valid 10-digit U.S. phone number."
            );
            return;
        }

        // Checks whether the username is already in use.
        if (databaseHelper.usernameExists(username)) {
            showFieldError(
                    etNewUsername,
                    "Username already exists. Choose another."
            );
            return;
        }

        // Saves the new account information to the database.
        boolean userAdded = databaseHelper.addUser(
                username,
                password,
                cleanPhoneNumber
        );

        // Shows a confirmation message if the account was created successfully.
        if (userAdded) {
            showAccountCreatedDialog();

        // Displays an error message if the account could not be created.
        } else {
            Toast.makeText(
                    this,
                    "Account could not be created. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    /**
     * Clears previous validation messages.
     */
    private void clearErrors() {
        etNewUsername.setError(null);
        etNewPassword.setError(null);
        etConfirmPassword.setError(null);
        etPhoneNumber.setError(null);
    }

    /**
     * Displays an error on the relevant input field.
     */
    private void showFieldError(
            EditText field,
            String message) {

        field.setError(message);
        field.requestFocus();
    }

    /**
     * Confirms successful registration before
     * returning to the login screen.
     */
    private void showAccountCreatedDialog() {

        // Displays a confirmation dialog after the account is created.
        new AlertDialog.Builder(this)
                .setTitle("Account Created Successfully")
                .setMessage(
                        "Your account has been created. " +
                        "You can now log in."
                )
                .setCancelable(false)
                .setPositiveButton(
                        "OK",
                        (dialog, which) -> finish()
                )
                .show();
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