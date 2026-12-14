package com.example.eventtrackingapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class CreateAccountActivity extends AppCompatActivity {

    private EditText etNewUsername;
    private EditText etNewPassword;
    private EditText etConfirmPassword;
    private EditText etPhoneNumber;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_account);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.createAccountLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Connects the input fields and buttons to the layout.
        etNewUsername = findViewById(R.id.etNewUsername);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        Button btnSubmitAccount = findViewById(R.id.btnSubmitAccount);
        Button btnCancelAccount = findViewById(R.id.btnCancelAccount);

        // Connects the activity to the database.
        databaseHelper = new DatabaseHelper(this);

        // Creates a new account when the button is selected.
        btnSubmitAccount.setOnClickListener(v -> createAccount());

        // Returns to the login screen without creating an account.
        btnCancelAccount.setOnClickListener(v -> finish());
    }

    // Checks the information entered and creates a new account.
    private void createAccount() {

        String username = etNewUsername.getText().toString().trim();
        String password = etNewPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();
        String phoneNumber = etPhoneNumber.getText().toString().trim();

        // Removes spaces, parentheses, dashes, and other formatting from the phone number.
        String cleanPhoneNumber = phoneNumber.replaceAll("[^0-9]", "");

        // Makes sure all fields have been completed.
        if (username.isEmpty() || password.isEmpty() ||
                confirmPassword.isEmpty() || phoneNumber.isEmpty()) {

            Toast.makeText(this,
                    "Please complete all fields.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Makes sure both passwords match.
        if (!password.equals(confirmPassword)) {
            Toast.makeText(this,
                    "Passwords do not match.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Makes sure the username is at least 5 characters.
        if (username.length() < 5) {
            Toast.makeText(this,
                    "Username must be at least 5 characters.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Makes sure the password is at least 8 characters.
        if (password.length() < 8) {
            Toast.makeText(this,
                    "Password must be at least 8 characters and include a letter, number, and special character.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // Makes sure the password contains a letter, number, and special character.
        if (!password.matches(".*[A-Za-z].*") ||
                !password.matches(".*[0-9].*") ||
                !password.matches(".*[^A-Za-z0-9].*")) {

            Toast.makeText(this,
                    "Password must include a letter, number, and special character.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // Makes sure the phone number contains exactly 10 digits.
        if (cleanPhoneNumber.length() != 10) {
            Toast.makeText(this,
                    "Phone number must be a 10-digit U.S. phone number.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Checks if the username is already being used.
        if (databaseHelper.usernameExists(username)) {
            Toast.makeText(this,
                    "Username already exists. Please choose another.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Saves the new user and phone number to the database.
        boolean userAdded = databaseHelper.addUser(
                username,
                password,
                cleanPhoneNumber
        );

        if (userAdded) {
            Toast.makeText(this,
                    "Account created successfully.",
                    Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this,
                    "Account could not be created.",
                    Toast.LENGTH_SHORT).show();
        }
    }
}