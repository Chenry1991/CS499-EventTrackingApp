package com.example.eventtrackingapp;

// Imports ContentValues to prepare values for database storage.
import android.content.ContentValues;
// Imports Context to access the application database.
import android.content.Context;
// Imports Cursor to read query results.
import android.database.Cursor;
// Imports SQLException to handle database errors.
import android.database.SQLException;
// Imports SQLiteDatabase to run database operations.
import android.database.sqlite.SQLiteDatabase;
// Imports SQLiteOpenHelper to manage database creation and upgrades.
import android.database.sqlite.SQLiteOpenHelper;
// Imports Log to record database warnings and errors.
import android.util.Log;

// Imports ArrayList to create lists of query values and dates.
import java.util.ArrayList;
// Imports Date to work with event dates.
import java.util.Date;
// Imports List to store collections of values.
import java.util.List;
// Imports Locale to keep frequency capitalization consistent.
import java.util.Locale;

/**
 * Manages the SQLite database for user accounts, events,
 * recurring schedules, and skipped occurrences.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database configuration and version information.
    // Identifies messages written to the database log.
    private static final String TAG = "DatabaseHelper";
    // Defines the name of the database file.
    private static final String DATABASE_NAME = "event_tracker.db";
    // Defines the current database version.
    private static final int DATABASE_VERSION = 4;
    // Defines the latest version supported by the upgrade code.
    private static final int LAST_MIGRATED_VERSION = 4;

    // User account table and column names.
    // Defines the table used to store user accounts.
    private static final String TABLE_USERS = "Users";
    // Identifies the unique ID of each user.
    private static final String USER_ID = "User_ID";
    // Identifies the column containing the username.
    private static final String USERNAME = "Username";
    // Identifies the column containing the password.
    private static final String PASSWORD = "Password";
    // Identifies the column containing the phone number.
    private static final String PHONE_NUMBER = "Phone_Number";

    // Event table and column names.
    // Defines the table used to store events.
    private static final String TABLE_EVENTS = "Events";
    // Identifies the unique ID of each event.
    private static final String EVENT_ID = "Event_ID";
    // Identifies the user who owns the event.
    private static final String EVENT_USER_ID = "User_ID";
    // Identifies the column containing the event name.
    private static final String EVENT_NAME = "Event_Name";
    // Identifies the column containing the event start date.
    private static final String EVENT_DATE = "Event_Date";
    // Identifies the column containing the event time.
    private static final String EVENT_TIME = "Event_Time";
    // Identifies the column containing additional event details.
    private static final String EVENT_DETAILS = "Event_Details";

    // Recurrence table and column names.
    // Defines the table used to store repeat settings.
    private static final String TABLE_RECURRENCE = "EventRecurrence";
    // Identifies the unique ID of each recurrence record.
    private static final String RECURRENCE_ID = "Recurrence_ID";
    // Links the recurrence record to its event.
    private static final String RECURRENCE_EVENT_ID = "Event_ID";
    // Identifies how often the event repeats.
    private static final String RECURRENCE_FREQUENCY = "Frequency";
    // Identifies the optional repeat end date.
    private static final String RECURRENCE_END_DATE = "End_Date";

    // Exception table and column names.
    // Defines the table used to store skipped occurrences.
    private static final String TABLE_EXCEPTIONS = "EventExceptions";
    // Identifies the unique ID of each exception record.
    private static final String EXCEPTION_ID = "Exception_ID";
    // Links the skipped occurrence to its event.
    private static final String EXCEPTION_EVENT_ID = "Event_ID";
    // Identifies the date of the skipped occurrence.
    private static final String EXCEPTION_DATE = "Exception_Date";

    /**
     * Creates the database helper for the application.
     * @param context the application context used to access the database
     */
    public DatabaseHelper(Context context) {
        // Passes the database name and version to the parent helper.
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Enables foreign-key enforcement so that deleting an event
     * also removes its recurrence settings.
     * @param db the database being configured
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        // Runs the parent database configuration.
        super.onConfigure(db);

        // Enables automatic deletion of related recurrence and exception records.
        db.setForeignKeyConstraintsEnabled(true);
    }

    /**
     * Creates the database tables for a new installation.
     * Usernames are unique and case-insensitive.
     * @param db the database in which the tables are created
     */
    @Override
    public void onCreate(SQLiteDatabase db) {

        // Stores account information and prevents duplicate usernames.
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " (" +
                        // Creates an automatically generated user ID.
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        // Requires a unique username regardless of capitalization.
                        USERNAME + " TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        // Requires a password for each account.
                        PASSWORD + " TEXT NOT NULL, " +
                        // Stores the user's phone number.
                        PHONE_NUMBER + " TEXT)"
        );

        // Keeps each event linked to the user who created it.
        db.execSQL(
                "CREATE TABLE " + TABLE_EVENTS + " (" +
                        // Creates an automatically generated event ID.
                        EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        // Stores the ID of the user who owns the event.
                        EVENT_USER_ID + " INTEGER, " +
                        // Stores the event name.
                        EVENT_NAME + " TEXT, " +
                        // Stores the event start date as text.
                        EVENT_DATE + " TEXT, " +
                        // Stores the event time as text.
                        EVENT_TIME + " TEXT, " +
                        // Stores additional event details.
                        EVENT_DETAILS + " TEXT)"
        );

        // Creates the additional tables introduced for recurring events.
        createRecurrenceTables(db);
    }

    /**
     * Creates the tables used to store recurring event settings
     * and skipped occurrences.
     * @param db the database in which the tables are created
     */
    private void createRecurrenceTables(SQLiteDatabase db) {

        // Creates the recurrence table to store the frequency and optional end date for each recurring event.
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_RECURRENCE + " (" +
                        // Creates an automatically generated recurrence ID.
                        RECURRENCE_ID +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        // Allows only one recurrence record per event.
                        RECURRENCE_EVENT_ID +
                        " INTEGER NOT NULL UNIQUE, " +
                        // Restricts the repeat frequency to the supported options.
                        RECURRENCE_FREQUENCY +
                        " TEXT NOT NULL CHECK (" +
                        RECURRENCE_FREQUENCY +
                        " IN ('DAILY','WEEKLY','MONTHLY')), " +
                        // Stores the optional recurrence end date.
                        RECURRENCE_END_DATE + " TEXT, " +
                        // Removes the recurrence record when its event is deleted.
                        "FOREIGN KEY(" + RECURRENCE_EVENT_ID +
                        ") REFERENCES " + TABLE_EVENTS +
                        "(" + EVENT_ID + ") ON DELETE CASCADE)"
        );

        // Prevents the same occurrence from being skipped more than once.
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_EXCEPTIONS + " (" +
                        // Creates an automatically generated exception ID.
                        EXCEPTION_ID +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        // Requires an event ID for each skipped occurrence.
                        EXCEPTION_EVENT_ID + " INTEGER NOT NULL, " +
                        // Requires a date for each skipped occurrence.
                        EXCEPTION_DATE + " TEXT NOT NULL, " +
                        // Prevents duplicate skipped dates for the same event.
                        "UNIQUE(" + EXCEPTION_EVENT_ID + ", " +
                        EXCEPTION_DATE + "), " +
                        // Removes skipped dates when their event is deleted.
                        "FOREIGN KEY(" + EXCEPTION_EVENT_ID +
                        ") REFERENCES " + TABLE_EVENTS +
                        "(" + EVENT_ID + ") ON DELETE CASCADE)"
        );
    }

    /**
     * Upgrades the database when the version changes.
     * Recreates the tables for databases older than version 4.
     * @param db the database being updated
     * @param oldVersion the previous database version
     * @param newVersion the new database version
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        // Checks whether the new database version has an upgrade defined.
        if (newVersion > LAST_MIGRATED_VERSION) {
            // Stops the upgrade if the new version is not supported.
            throw new IllegalStateException(
                    "No migration defined for database version " + newVersion);
        }

        // Deletes the existing tables and recreates them for database version 4.
        if (oldVersion < 4) {
            // Records a warning before rebuilding the database.
            Log.w(TAG, "Rebuilding pre-release database from version "
                    + oldVersion + " to " + newVersion);

            // Removes skipped occurrence records first.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXCEPTIONS);
            // Removes the recurrence table before the event table.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECURRENCE);
            // Removes the existing event table.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
            // Removes the existing user table.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            // Recreates the tables, without preserving the old records.
            onCreate(db);
            // Stops after rebuilding the database.
            return;
        }
    }

    /**
     * Creates a new user account.
     * Usernames must be unique and are not case-sensitive.
     * Known limitation: passwords are stored in plain text.
     * @param username the username for the new account
     * @param password the password for the new account
     * @param phoneNumber the phone number for the new account
     * @return true if the account was created, or false otherwise
     */
    public boolean addUser(
            String username,
            String password,
            String phoneNumber) {

        // Checks for a missing username, password, or phone number.
        if (username == null || username.trim().isEmpty()
                || password == null || phoneNumber == null) {
            // Returns false when required account information is missing.
            return false;
        }

        // Removes extra spaces from the username before checking and saving it.
        String cleanUsername = username.trim();

        // Opens the database for writing.
        SQLiteDatabase db = getWritableDatabase();

        // Starts a transaction for the account creation process.
        db.beginTransaction();

        try {

            // Checks whether the username already exists before creating the account.
            try (Cursor cursor = db.query(
                    // Searches the user table.
                    TABLE_USERS,
                    // Retrieves only the user ID because no other columns are needed.
                    new String[]{USER_ID},
                    // Compares usernames without considering capitalization.
                    USERNAME + " = ? COLLATE NOCASE",
                    // Supplies the cleaned username for the query placeholder.
                    new String[]{cleanUsername},
                    null,
                    null,
                    null)) {

                // Checks whether the query returned an existing account.
                if (cursor.moveToFirst()) {
                    // Stops account creation when the username is already used.
                    return false;
                }
            }

            // Prepares the username, password, and phone number for the new account.
            ContentValues values = new ContentValues();

            // Stores the cleaned username.
            values.put(USERNAME, cleanUsername);
            // Stores the password as entered.
            values.put(PASSWORD, password);
            // Stores the supplied phone number.
            values.put(PHONE_NUMBER, phoneNumber);

            // Inserts the new account into the database without allowing duplicate usernames.
            long result = db.insertWithOnConflict(
                    // Inserts the account into the user table.
                    TABLE_USERS,
                    null,
                    // Supplies the new account values.
                    values,
                    // Ignores inserts that conflict with a database constraint.
                    SQLiteDatabase.CONFLICT_IGNORE
            );

            // Checks whether the insert failed or was ignored.
            if (result == -1) {
                // Returns false without committing the transaction.
                return false;
            }

            // Marks the transaction as successful after the account is created.
            db.setTransactionSuccessful();
            // Returns true after marking the account creation successful.
            return true;

        // Logs any database errors and returns false if the account cannot be created.
        } catch (SQLException ex) {

            // Records the account creation error in the log.
            Log.e(TAG, "Account creation failed", ex);
            // Reports that the account could not be created.
            return false;

        // Ends the transaction and saves or rolls back the changes.
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Checks whether a username already exists.
     * @param username the username to check
     * @return true if the username exists, or false otherwise
     */
    public boolean usernameExists(String username) {

        // Checks whether a usable username was provided.
        if (username == null || username.trim().isEmpty()) {
            // Returns false without querying an empty username.
            return false;
        }

        // Searches the database for a matching username, ignoring capitalization.
        try (Cursor cursor = getReadableDatabase().query(
                // Searches the user table for an existing account.
                TABLE_USERS,
                // Retrieves only the user ID.
                new String[]{USER_ID},
                // Ignores capitalization when comparing usernames.
                USERNAME + " = ? COLLATE NOCASE",
                // Supplies the trimmed username as a query value.
                new String[]{username.trim()},
                null,
                null,
                null)) {

            // Returns true if a matching username was found.
            return cursor.moveToFirst();
        }
    }

    /**
     * Checks whether the username and password match an existing account.
     * Usernames are not case-sensitive, but passwords are.
     * Known limitation: passwords are stored in plain text.
     * @param username the username to check
     * @param password the password to check
     * @return true if the login information matches, or false otherwise
     */
    public boolean checkUser(String username, String password) {

        // Checks whether either login value is missing.
        if (username == null || password == null) {
            // Rejects login when either value is null.
            return false;
        }

        // Searches the database for an account with the matching username and password.
        try (Cursor cursor = getReadableDatabase().query(
                // Searches the user table for matching credentials.
                TABLE_USERS,
                // Retrieves only the user ID.
                new String[]{USER_ID},
                // Compares the username without considering capitalization.
                USERNAME + " = ? COLLATE NOCASE AND " +
                        // Requires the password to match exactly.
                        PASSWORD + " = ?",
                // Supplies the username and password separately from the SQL.
                new String[]{username.trim(), password},
                null,
                null,
                null)) {

            // Returns true if the username and password match an existing account.
            return cursor.moveToFirst();
        }
    }

    /**
     * Retrieves the user ID associated with a username.
     * @param username the username to look up
     * @return the user ID, or -1 if the user is not found
     */
    public int getUserId(String username) {

        // Checks whether a username was supplied.
        if (username == null) {
            // Returns -1 when no username is available.
            return -1;
        }

        // Searches the database for the user ID associated with the username.
        try (Cursor cursor = getReadableDatabase().query(
                // Searches the user table.
                TABLE_USERS,
                // Requests only the user ID column.
                new String[]{USER_ID},
                // Matches the username regardless of capitalization.
                USERNAME + " = ? COLLATE NOCASE",
                // Supplies the trimmed username for the lookup.
                new String[]{username.trim()},
                null,
                null,
                null)) {

            // Returns the matching user ID, or -1 if the username was not found.
            return cursor.moveToFirst()
                    // Reads the ID from the first returned column.
                    ? cursor.getInt(0)
                    : -1;
        }
    }

    /**
     * Retrieves the phone number associated with a username.
     * @param username the username to look up
     * @return the saved phone number, or an empty string if none is found
     */
    public String getPhoneNumber(String username) {

        // Checks whether a username was supplied.
        if (username == null) {
            // Returns an empty string when the username is missing.
            return "";
        }

        // Searches the database for the phone number associated with the username.
        try (Cursor cursor = getReadableDatabase().query(
                // Searches the user table.
                TABLE_USERS,
                // Requests only the phone number column.
                new String[]{PHONE_NUMBER},
                // Matches the username regardless of capitalization.
                USERNAME + " = ? COLLATE NOCASE",
                // Supplies the trimmed username for the lookup.
                new String[]{username.trim()},
                null,
                null,
                null)) {

            // Returns an empty string if no matching user was found.
            if (!cursor.moveToFirst()) {
                return "";
            }

            // Reads the phone number from the first returned column.
            String phone = cursor.getString(0);

            // Returns the saved phone number, or an empty string if no number is stored.
            return phone == null ? "" : phone;
        }
    }

    /**
     * Checks whether a user already has an event with the same
     * name, date, and time.
     * @param db the database used to check for duplicates
     * @param userId the ID of the user who owns the event
     * @param excludedEventId the event ID to exclude from the check, or -1
     * @param name the event name to check
     * @param date the event date to check
     * @param time the event time to check
     * @return true if a duplicate event exists, or false otherwise
     */
    private boolean duplicateExists(
            SQLiteDatabase db,
            int userId,
            int excludedEventId,
            String name,
            String date,
            String time) {

        // Sets up the query to find events with the same user ID, name, date, and time.
        String selection =
                // Limits the duplicate check to the current user's events.
                EVENT_USER_ID + " = ? AND " +
                // Requires the event name to match.
                EVENT_NAME + " = ? AND " +
                // Requires the event date to match.
                EVENT_DATE + " = ? AND " +
                // Requires the event time to match.
                EVENT_TIME + " = ?";

        // Adds the user ID, event name, date, and time to the query values.
        List<String> args = new ArrayList<>();

        // Adds the user ID to the query values.
        args.add(String.valueOf(userId));
        // Adds the event name to the query values.
        args.add(name);
        // Adds the event date to the query values.
        args.add(date);
        // Adds the event time to the query values.
        args.add(time);

        // Excludes the current event ID when checking for duplicates during editing.
        if (excludedEventId != -1) {

            // Prevents an event from being treated as a duplicate of itself.
            selection += " AND " + EVENT_ID + " != ?";
            // Supplies the ID of the event being edited.
            args.add(String.valueOf(excludedEventId));
        }

        // Searches the database for an event that matches the specified information.
        try (Cursor cursor = db.query(
                // Searches the event table.
                TABLE_EVENTS,
                // Retrieves only the event ID.
                new String[]{EVENT_ID},
                // Uses the duplicate conditions prepared above.
                selection,
                // Converts the query values into an array.
                args.toArray(new String[0]),
                null,
                null,
                null)) {

            // Returns true if a matching event was found.
            return cursor.moveToFirst();
        }
    }

    /**
     * Retrieves all events belonging to a specific user.
     * @param userId the ID of the user whose events are being retrieved
     * @return a Cursor containing the user's events
     */
    public Cursor getAllEvents(int userId) {

        // Retrieves all events belonging to the user, sorted by date and time.
        return getReadableDatabase().query(
                // Retrieves records from the event table.
                TABLE_EVENTS,
                null,
                // Limits the results to events owned by the user.
                EVENT_USER_ID + " = ?",
                // Supplies the current user's ID.
                new String[]{String.valueOf(userId)},
                null,
                null,
                // Sorts the stored date and time text in ascending order.
                EVENT_DATE + " ASC, " + EVENT_TIME + " ASC"
        );
    }

    /**
     * Retrieves a specific event belonging to a user.
     * @param userId the ID of the user who owns the event
     * @param eventId the ID of the event to retrieve
     * @return a Cursor containing the event, or an empty Cursor if not found
     */
    public Cursor getEvent(int userId, int eventId) {

        // Searches the database for the specified event belonging to the user.
        return getReadableDatabase().query(
                // Searches the event table.
                TABLE_EVENTS,
                null,
                // Requires both the user ID and event ID to match.
                EVENT_USER_ID + " = ? AND " + EVENT_ID + " = ?",
                new String[]{
                        // Supplies the user ID for the first placeholder.
                        String.valueOf(userId),
                        // Supplies the event ID for the second placeholder.
                        String.valueOf(eventId)
                },
                null,
                null,
                null
        );
    }

    /**
     * Deletes an event belonging to a specific user.
     * Recurrence settings and skipped occurrences are also deleted.
     * @param userId the ID of the user who owns the event
     * @param eventId the ID of the event to delete
     * @return true if the event was deleted, or false otherwise
     */
    public boolean deleteEvent(int userId, int eventId) {

        // Deletes the specified event only if it belongs to the user.
        return getWritableDatabase().delete(
                // Deletes records from the event table.
                TABLE_EVENTS,
                // Limits deletion to the specified event and owner.
                EVENT_USER_ID + " = ? AND " + EVENT_ID + " = ?",
                new String[]{
                        // Supplies the ID of the event owner.
                        String.valueOf(userId),
                        // Supplies the ID of the event being deleted.
                        String.valueOf(eventId)
                }
        // Returns true if at least one record was deleted.
        ) > 0;
    }

    /**
     * Stores the frequency and optional end date of a recurring event.
     * The end date uses yyyy-MM-dd format, or null if no end date is set.
     */
    public static class Recurrence {

        // Stores how often the event repeats.
        public final String frequency;
        // Stores the optional repeat end date.
        public final String endDate;

        /**
         * Creates a recurrence record with a frequency and optional end date.
         * @param frequency how often the event repeats
         * @param endDate the recurrence end date, or null if no end date is set
         */
        public Recurrence(String frequency, String endDate) {
            // Assigns the supplied repeat frequency.
            this.frequency = frequency;
            // Assigns the supplied end date.
            this.endDate = endDate;
        }
    }

    /**
     * Retrieves the start date of an event belonging to a specific user.
     * @param db the database used to retrieve the event
     * @param userId the ID of the user who owns the event
     * @param eventId the ID of the event to look up
     * @return the event's start date, or null if the event is not found
     * or does not belong to the user
     */
    private String getOwnedEventDate(
            SQLiteDatabase db,
            int userId,
            int eventId) {

        // Searches for the event's start date using the event ID and user ID.
        try (Cursor cursor = db.query(
                // Searches the event table.
                TABLE_EVENTS,
                // Requests only the event start date.
                new String[]{EVENT_DATE},
                // Requires the event ID and owner ID to match.
                EVENT_ID + " = ? AND " + EVENT_USER_ID + " = ?",
                new String[]{
                        // Supplies the event ID.
                        String.valueOf(eventId),
                        // Supplies the user ID.
                        String.valueOf(userId)
                },
                null,
                null,
                null)) {

            // Returns the event's start date if found, or null if no matching event exists.
            return cursor.moveToFirst()
                    // Reads the saved start date from the first column.
                    ? cursor.getString(0)
                    : null;
        }
    }

    /**
     * Validates the recurrence frequency and dates before saving them.
     * @param startDate the event's start date
     * @param frequency how often the event repeats
     * @param endDate the optional recurrence end date
     * @return the validated recurrence values for database storage
     * @throws IllegalArgumentException if the frequency or dates are invalid
     */
    private ContentValues recurrenceValues(
            String startDate,
            String frequency,
            String endDate) {

        // Checks whether a repeat frequency was supplied.
        if (frequency == null) {

            // Rejects recurrence settings without a frequency.
            throw new IllegalArgumentException(
                    "Frequency is required."
            );
        }

        // Converts the frequency to uppercase before checking if it is valid.
        String normalized =
                frequency.trim().toUpperCase(Locale.US);

        // Checks that the frequency is daily, weekly, or monthly.
        if (!normalized.equals("DAILY") &&
                !normalized.equals("WEEKLY") &&
                !normalized.equals("MONTHLY")) {

            // Rejects frequencies outside the supported options.
            throw new IllegalArgumentException(
                    "Invalid recurrence frequency."
            );
        }

        // Converts the event's start date into a Date object for validation.
        Date start =
                RecurrenceCalculator.tryParseDate(startDate);

        // Rejects the start date if it could not be converted into a valid date.
        if (start == null) {

            // Rejects an event start date that could not be parsed.
            throw new IllegalArgumentException(
                    "Invalid event start date."
            );
        }

        // Prepares the validated recurrence frequency for database storage.
        ContentValues values = new ContentValues();

        // Stores the normalized frequency in the recurrence values.
        values.put(RECURRENCE_FREQUENCY, normalized);

        // Allows recurring events to have an optional end date.
        if (endDate == null || endDate.trim().isEmpty()) {

            // Stores a database null when no end date is supplied.
            values.putNull(RECURRENCE_END_DATE);

        } else {

            // Attempts to parse the supplied repeat end date.
            Date end =
                    RecurrenceCalculator.tryParseDate(endDate);

            // Verifies that the end date is valid and does not come before the start date.
            if (end == null || end.before(start)) {

                // Rejects an invalid end date or one before the start date.
                throw new IllegalArgumentException(
                        "Recurrence end date is invalid."
                );
            }

            // Converts the validated end date to a consistent format for database storage.
            values.put(
                    RECURRENCE_END_DATE,
                    RecurrenceCalculator.isoDate(end)
            );
        }

        // Returns the validated recurrence settings for database storage.
        return values;
    }

    /**
     * Retrieves the recurrence settings for an event owned by a specific user.
     * @param userId the ID of the user who owns the event
     * @param eventId the ID of the event to look up
     * @return the event's recurrence settings, or null if no recurrence exists
     * or the event does not belong to the user
     */
    public Recurrence getRecurrence(int userId, int eventId) {

        // Retrieves recurrence settings only for an event owned by the user.
        String sql =
                // Selects the saved repeat frequency.
                "SELECT r." + RECURRENCE_FREQUENCY +
                // Also selects the optional repeat end date.
                ", r." + RECURRENCE_END_DATE +
                // Uses the recurrence table with the alias r.
                " FROM " + TABLE_RECURRENCE + " r" +
                // Joins the event table to check event ownership.
                " JOIN " + TABLE_EVENTS + " e ON " +
                "r." + RECURRENCE_EVENT_ID +
                " = e." + EVENT_ID +
                // Limits the results to the requested event.
                " WHERE e." + EVENT_ID + " = ?" +
                // Requires the event to belong to the current user.
                " AND e." + EVENT_USER_ID + " = ?";

        // Runs the query and automatically closes the cursor afterward.
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql,
                new String[]{
                        // Supplies the event ID for the first placeholder.
                        String.valueOf(eventId),
                        // Supplies the user ID for the second placeholder.
                        String.valueOf(userId)
                })) {

            // Returns null if no recurrence settings are found for the event.
            if (!cursor.moveToFirst()) {
                return null;
            }

            // Returns the event's recurrence frequency and optional end date.
            return new Recurrence(
                    // Reads the frequency from the first returned column.
                    cursor.getString(0),
                    // Reads the end date from the second returned column.
                    cursor.getString(1)
            );
        }
    }

    /**
     * Removes all skipped occurrence dates associated with an event.
     * @param db the database used to delete the skipped dates
     * @param eventId the ID of the event whose skipped dates are being removed
     */
    private void deleteAllExceptions(
            SQLiteDatabase db,
            int eventId) {

        // Deletes all skipped occurrence dates associated with the event.
        db.delete(
                // Deletes records from the skipped occurrence table.
                TABLE_EXCEPTIONS,
                // Limits deletion to the specified event.
                EXCEPTION_EVENT_ID + " = ?",
                // Supplies the event ID for the deletion.
                new String[]{String.valueOf(eventId)}
        );
    }

    /**
     * Skips a specific occurrence of a recurring event.
     * The date must be a valid occurrence that has not already been skipped.
     * @param userId the ID of the user who owns the event
     * @param eventId the ID of the recurring event
     * @param exceptionDate the date of the occurrence to skip
     * @return true if the skipped date was added, or false if the date
     * is invalid, the event is not owned by the user, or the save fails
     */
    public boolean addException(
            int userId,
            int eventId,
            String exceptionDate) {

        // Opens the database for writing skipped dates.
        SQLiteDatabase db = getWritableDatabase();

        // Verifies that the event belongs to the user and has recurrence settings.
        // Retrieves the start date only if the user owns the event.
        String start = getOwnedEventDate(db, userId, eventId);
        // Retrieves the repeat settings for the owned event.
        Recurrence recurrence = getRecurrence(userId, eventId);

        // Returns false if the event is not found or does not have recurrence settings.
        if (start == null || recurrence == null) {
            return false;
        }

        // Converts the event's start date and skipped date into Date objects for validation.
        Date startDate =
                RecurrenceCalculator.tryParseDate(start);

        // Attempts to parse the occurrence date being skipped.
        Date target =
                RecurrenceCalculator.tryParseDate(exceptionDate);

        // Returns false if either date is invalid.
        if (startDate == null || target == null) {
            return false;
        }

        // Verifies that the skipped date matches the event's recurrence schedule.
        if (!RecurrenceCalculator.isOccurrence(
                // Passes the original series start date.
                startDate,
                // Passes the date the user wants to skip.
                target,
                // Passes the saved repeat frequency.
                recurrence.frequency)) {

            // Rejects dates that are not part of the recurring schedule.
            return false;
        }

        // Verifies that the skipped date does not fall after the recurrence end date.
        if (recurrence.endDate != null) {

            // Attempts to parse the saved recurrence end date.
            Date end =
                    RecurrenceCalculator.tryParseDate(
                            recurrence.endDate
                    );

            // Checks for an invalid end date or a target date after it.
            if (end == null || target.after(end)) {
                // Rejects occurrences outside the valid date range.
                return false;
            }
        }

        // Prepares the event ID and skipped date for database storage.
        ContentValues values = new ContentValues();

        // Links the skipped occurrence to its event.
        values.put(EXCEPTION_EVENT_ID, eventId);

        // Stores the skipped date in a consistent format.
        values.put(
                EXCEPTION_DATE,
                RecurrenceCalculator.isoDate(target)
        );

        // Saves the skipped date while preventing duplicate entries.
        return db.insertWithOnConflict(
                // Inserts the skipped date into the exception table.
                TABLE_EXCEPTIONS,
                null,
                // Supplies the event ID and formatted date.
                values,
                // Ignores duplicate skipped dates.
                SQLiteDatabase.CONFLICT_IGNORE
        // Returns true when the insert does not return -1.
        ) != -1;
    }

    /**
     * Retrieves the skipped occurrence dates for an event owned by a specific user.
     * @param userId the ID of the user who owns the event
     * @param eventId the ID of the event to look up
     * @return a list of skipped dates in yyyy-MM-dd format,
     * or an empty list if none are found
     */
    public List<String> getExceptions(int userId, int eventId) {

        // Creates an empty list to hold the skipped dates.
        List<String> dates = new ArrayList<>();

        // Retrieves skipped dates only for an event owned by the user.
        String sql =
                // Selects the skipped occurrence date.
                "SELECT x." + EXCEPTION_DATE +
                // Uses the exception table with the alias x.
                " FROM " + TABLE_EXCEPTIONS + " x" +
                // Joins the event table to check ownership.
                " JOIN " + TABLE_EVENTS + " e ON " +
                "x." + EXCEPTION_EVENT_ID +
                " = e." + EVENT_ID +
                // Limits the results to the selected event.
                " WHERE e." + EVENT_ID + " = ?" +
                // Requires the event to belong to the current user.
                " AND e." + EVENT_USER_ID + " = ?" +
                // Sorts skipped dates from earliest to latest.
                " ORDER BY x." + EXCEPTION_DATE + " ASC";

        // Runs the query and automatically closes the cursor afterward.
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql,
                new String[]{
                        // Supplies the event ID.
                        String.valueOf(eventId),
                        // Supplies the user ID.
                        String.valueOf(userId)
                })) {

            // Adds each skipped date found in the database to the list.
            while (cursor.moveToNext()) {
                // Reads the date from the first column and adds it to the list.
                dates.add(cursor.getString(0));
            }
        }

        // Returns the list of skipped dates for the event.
        return dates;
    }

    /**
     * Creates or updates an event and its recurrence settings in a single
     * transaction. If any step fails, the changes are not saved.
     * @param userId the ID of the user who owns the event
     * @param eventId -1 to create a new event, or an existing event ID to update
     * @param name the name of the event
     * @param date the event's start date
     * @param time the event's time
     * @param details additional information about the event
     * @param frequency DAILY, WEEKLY, MONTHLY, or null for a one-time event
     * @param endDate the optional recurrence end date
     * @return the saved event ID, or -1 if the save fails
     */
    public int saveEventWithRecurrence(
            int userId,
            int eventId,
            String name,
            String date,
            String time,
            String details,
            String frequency,
            String endDate) {

        // Checks that the event has valid IDs, a name, and a time.
        if (userId < 0 || eventId < -1 ||
                name == null || name.trim().isEmpty() ||
                time == null || time.trim().isEmpty()) {

            // Stops saving when required event information is invalid.
            return -1;
        }

        // Validates the event's start date before converting it to a consistent format.
        Date parsedStart =
                RecurrenceCalculator.tryParseDate(date);

        // Checks whether the start date could be parsed.
        if (parsedStart == null) {
            // Returns -1 when the start date is invalid.
            return -1;
        }

        // Formats the start date for consistent database storage.
        String isoStart =
                RecurrenceCalculator.isoDate(parsedStart);

        // Leave recurrence settings empty for one-time events.
        ContentValues newRecurrenceValues = null;

        // Validates and prepares recurrence settings if the event repeats.
        try {

            // Checks whether the event has a repeat frequency.
            if (frequency != null) {

                // Prepares the validated recurrence settings before opening a transaction.
                newRecurrenceValues = recurrenceValues(
                        isoStart,
                        frequency,
                        endDate
                );
            }

        // Handles invalid recurrence settings.
        } catch (IllegalArgumentException ex) {
            // Stops saving if recurrence validation fails.
            return -1;
        }

        // Opens the database for writing event information.
        SQLiteDatabase db = getWritableDatabase();

        // Saves the event and recurrence settings together so changes can be rolled back if needed.
        db.beginTransaction();

        try {

            // Keeps the existing ID until a new event ID is generated.
            int savedEventId = eventId;
            // Stores the original start date when editing an event.
            String previousStart = null;

            // Verifies ownership before updating an existing event.
            if (eventId != -1) {

                // Retrieves the original start date and checks event ownership.
                previousStart = getOwnedEventDate(
                        db,
                        userId,
                        eventId
                );

                // Checks whether an owned event was found.
                if (previousStart == null) {
                    // Stops saving if the event is missing or belongs to another user.
                    return -1;
                }
            }

            // Prevents the creation of a duplicate event with the same name, date, and time.
            if (duplicateExists(
                    db,
                    userId,
                    eventId,
                    // Uses the trimmed event name for the duplicate check.
                    name.trim(),
                    // Uses the normalized start date for the duplicate check.
                    isoStart,
                    // Uses the trimmed event time for the duplicate check.
                    time.trim())) {

                // Stops saving when a duplicate event is found.
                return -1;
            }

            // Prepares the event information for database storage.
            ContentValues eventValues = new ContentValues();

            // Stores the event name without extra surrounding whitespace.
            eventValues.put(EVENT_NAME, name.trim());
            // Stores the normalized event start date.
            eventValues.put(EVENT_DATE, isoStart);
            // Stores the event time without extra surrounding whitespace.
            eventValues.put(EVENT_TIME, time.trim());

            // Stores an empty string when no event details are provided.
            eventValues.put(
                    EVENT_DETAILS,
                    details == null ? "" : details
            );

            // Creates a new event and use its generated ID for the recurrence settings.
            if (eventId == -1) {

                // Links the new event to the current user.
                eventValues.put(EVENT_USER_ID, userId);

                // Inserts the event and retrieves its generated ID.
                long inserted = db.insertOrThrow(
                        TABLE_EVENTS,
                        // Allows SQLite to use its default null-column handling.
                        null,
                        // Supplies the prepared event values.
                        eventValues
                );

                // Verifies that the new event was created with a valid ID.
                if (inserted <= 0 ||
                        inserted > Integer.MAX_VALUE) {

                    // Stops saving if the generated ID cannot be used as an int.
                    return -1;
                }

                // Converts the generated ID to an integer for later use.
                savedEventId = (int) inserted;

            } else {

                // Updates the existing event only if it belongs to the user.
                // Stores the number of event records updated.
                int updated = db.update(
                        // Updates the event table.
                        TABLE_EVENTS,
                        // Supplies the prepared event values.
                        eventValues,
                        // Requires the event ID and owner ID to match.
                        EVENT_ID + " = ? AND " +
                                EVENT_USER_ID + " = ?",
                        new String[]{
                                // Supplies the existing event ID.
                                String.valueOf(eventId),
                                // Supplies the current user's ID.
                                String.valueOf(userId)
                        }
                );

                // Returns -1 if the existing event was not updated.
                if (updated != 1) {
                    return -1;
                }
            }

            // Retrieves the existing recurrence settings to determine if the event already repeats.
            // Stores the previous repeat frequency if one exists.
            String previousFrequency = null;
            // Tracks whether the event already has recurrence settings.
            boolean hadRecurrence = false;

            // Searches for recurrence settings linked to the saved event.
            try (Cursor cursor = db.query(
                    TABLE_RECURRENCE,
                    // Retrieves only the saved repeat frequency.
                    new String[]{RECURRENCE_FREQUENCY},
                    RECURRENCE_EVENT_ID + " = ?",
                    // Supplies the saved event ID for the lookup.
                    new String[]{String.valueOf(savedEventId)},
                    null,
                    null,
                    null)) {

                // Records the existing recurrence frequency if one is found
                if (cursor.moveToFirst()) {

                    // Records that recurrence settings already exist.
                    hadRecurrence = true;
                    // Stores the previous frequency for comparison.
                    previousFrequency = cursor.getString(0);
                }
            }

            // Removes any existing recurrence settings and skipped dates for one-time events.
            if (newRecurrenceValues == null) {

                // Removes skipped dates that no longer apply to a one-time event.
                deleteAllExceptions(db, savedEventId);

                // Removes the saved recurrence record for the event.
                db.delete(
                        TABLE_RECURRENCE,
                        RECURRENCE_EVENT_ID + " = ?",
                        new String[]{String.valueOf(savedEventId)}
                );

            } else {

                // Retrieves the new recurrence frequency and optional end date.
                // Reads the validated repeat frequency.
                String newFrequency =
                        newRecurrenceValues.getAsString(
                                RECURRENCE_FREQUENCY
                        );

                // Reads the validated optional end date.
                String newEnd =
                        newRecurrenceValues.getAsString(
                                RECURRENCE_END_DATE
                        );

                // Updates the existing recurrence settings or creates them if they do not exist.
                if (hadRecurrence) {

                    // Updates the existing recurrence record and counts the affected rows.
                    int updated = db.update(
                            TABLE_RECURRENCE,
                            newRecurrenceValues,
                            // Limits the update to the saved event's recurrence record.
                            RECURRENCE_EVENT_ID + " = ?",
                            new String[]{
                                    String.valueOf(savedEventId)
                            }
                    );

                    // Returns -1 if the recurrence settings were not updated.
                    if (updated != 1) {
                        return -1;
                    }

                } else {

                    // Links the new recurrence settings to the saved event.
                    newRecurrenceValues.put(
                            RECURRENCE_EVENT_ID,
                            savedEventId
                    );

                    // Inserts recurrence settings for an event that did not previously repeat.
                    db.insertOrThrow(
                            TABLE_RECURRENCE,
                            null,
                            newRecurrenceValues
                    );
                }

                // Compares the dates in the same format to check if the start date changed.
                // Attempts to parse the previous event start date.
                Date oldStart =
                        RecurrenceCalculator.tryParseDate(previousStart);

                // Tracks whether an existing start date differs from the new date.
                boolean startChanged =
                        previousStart != null &&
                        (oldStart == null ||
                         !isoStart.equals(
                                 RecurrenceCalculator.isoDate(oldStart)
                         ));

                // Checks whether the recurrence frequency has changed.
                // Tracks whether an existing repeat frequency has changed.
                boolean frequencyChanged =
                        hadRecurrence &&
                        !newFrequency.equals(previousFrequency);

                // Removes skipped dates if the event's start date or recurrence frequency changes.
                if (startChanged || frequencyChanged) {

                    // Clears skipped dates because the previous schedule has changed.
                    deleteAllExceptions(db, savedEventId);

                // Checks whether an end date is set when the schedule is otherwise unchanged.
                } else if (newEnd != null) {

                    // Removes skipped dates that fall after the new recurrence end date.
                    db.delete(
                            // Deletes records from the skipped occurrence table.
                            TABLE_EXCEPTIONS,
                            // Limits deletion to skipped dates for the saved event.
                            EXCEPTION_EVENT_ID + " = ? AND " +
                                    // Removes only dates after the new repeat end date.
                                    EXCEPTION_DATE + " > ?",
                            new String[]{
                                    // Supplies the saved event ID.
                                    String.valueOf(savedEventId),
                                    // Supplies the new end date for comparison.
                                    newEnd
                            }
                    );
                }
            }

            // Commits only after both the event and recurrence changes succeed.
            db.setTransactionSuccessful();
            // Returns the saved event ID after marking the transaction successful.
            return savedEventId;

        // Logs any errors that prevent the event and recurrence settings from being saved.
        } catch (SQLException | IllegalArgumentException ex) {

            // Records the database or validation error in the log.
            Log.e(
                    TAG,
                    "Event and recurrence save failed",
                    ex
            );

            // Returns -1 to indicate that the save failed.
            return -1;

        // Ends the transaction, committing successful changes or rolling back failed ones.
        } finally {

            db.endTransaction();
        }
    }
}