package com.example.eventtrackingapp;

// Imports ContentValues to prepare database records.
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

// Imports Log to record database errors and warnings.
import android.util.Log;

// Imports ArrayList to store query values and skipped dates.
import java.util.ArrayList;

// Imports Date to validate event dates.
import java.util.Date;

// Imports List to represent collections of values.
import java.util.List;

// Imports Locale to keep frequency capitalization consistent.
import java.util.Locale;

/**
 * Manages the SQLite database for user accounts, events,
 * recurring schedules, and skipped occurrences.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database configuration and version information.
    // Identifies messages written to the application log.
    private static final String TAG = "DatabaseHelper";
    
    // Defines the database file name.
    private static final String DATABASE_NAME = "event_tracker.db";
    
    // Defines the current database version.
    private static final int DATABASE_VERSION = 4;
    
    // Identifies the latest version supported by the upgrade method.
    private static final int LAST_MIGRATED_VERSION = 4;

    // User account table and column names.
    // Names the table containing user accounts.
    private static final String TABLE_USERS = "Users";
    
    // Identifies each user account.
    private static final String USER_ID = "User_ID";
    
    // Stores the account username.
    private static final String USERNAME = "Username";
    
    // Stores the account password.
    private static final String PASSWORD = "Password";
    
    // Stores the user's phone number.
    private static final String PHONE_NUMBER = "Phone_Number";

    // Event table and column names.
    // Names the table containing saved events.
    private static final String TABLE_EVENTS = "Events";
   
    // Identifies each event.
    private static final String EVENT_ID = "Event_ID";
    
    // Identifies the user who owns the event.
    private static final String EVENT_USER_ID = "User_ID";
    
    // Stores the event name.
    private static final String EVENT_NAME = "Event_Name";
    
    // Stores the event start date.
    private static final String EVENT_DATE = "Event_Date";
    
    // Stores the event time.
    private static final String EVENT_TIME = "Event_Time";
    
    // Stores additional event information.
    private static final String EVENT_DETAILS = "Event_Details";

    // Recurrence table and column names.
    // Names the table containing repeat settings.
    private static final String TABLE_RECURRENCE = "EventRecurrence";
    
    // Identifies each recurrence record.
    private static final String RECURRENCE_ID = "Recurrence_ID";
    
    // Links the recurrence record to an event.
    private static final String RECURRENCE_EVENT_ID = "Event_ID";
    
    // Stores how often the event repeats.
    private static final String RECURRENCE_FREQUENCY = "Frequency";
    
    // Stores the optional repeat end date.
    private static final String RECURRENCE_END_DATE = "End_Date";

    // Exception table and column names.
    // Names the table containing skipped occurrences.
    private static final String TABLE_EXCEPTIONS = "EventExceptions";
    
    // Identifies each skipped occurrence record.
    private static final String EXCEPTION_ID = "Exception_ID";
    
    // Links the skipped date to an event.
    private static final String EXCEPTION_EVENT_ID = "Event_ID";
    
    // Stores the date that should be skipped.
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
                        
                        // Generates a unique ID for each account.
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        
                        // Requires a username and prevents case-insensitive duplicates.
                        USERNAME + " TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        
                        // Requires a password for each account.
                        PASSWORD + " TEXT NOT NULL, " +
                        
                        // Stores the phone number as text.
                        PHONE_NUMBER + " TEXT)"
        );

        // Keeps each event linked to the user who created it.
        db.execSQL(
                "CREATE TABLE " + TABLE_EVENTS + " (" +
                        
                        // Generates a unique ID for each event.
                        EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        
                        // Stores the ID of the event owner.
                        EVENT_USER_ID + " INTEGER, " +
                        
                        // Stores the event name as text.
                        EVENT_NAME + " TEXT, " +
                        
                        // Stores the event date as text.
                        EVENT_DATE + " TEXT, " +
                        
                        // Stores the event time as text.
                        EVENT_TIME + " TEXT, " +
                        
                        // Stores the optional event details.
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
                        
                        // Defines the primary key for recurrence records.
                        RECURRENCE_ID +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        
                        // Allows only one recurrence record per event.
                        RECURRENCE_EVENT_ID +
                        " INTEGER NOT NULL UNIQUE, " +
                        
                        // Requires a frequency from the supported options.
                        RECURRENCE_FREQUENCY +
                        " TEXT NOT NULL CHECK (" +
                        RECURRENCE_FREQUENCY +
                        " IN ('DAILY','WEEKLY','MONTHLY')), " +
                        
                        // Allows the end date to be empty.
                        RECURRENCE_END_DATE + " TEXT, " +
                        
                        // Removes the recurrence record when its event is deleted.
                        "FOREIGN KEY(" + RECURRENCE_EVENT_ID +
                        ") REFERENCES " + TABLE_EVENTS +
                        "(" + EVENT_ID + ") ON DELETE CASCADE)"
        );

        // Prevents the same occurrence from being skipped more than once.
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_EXCEPTIONS + " (" +
                        
                        // Defines the primary key for skipped dates.
                        EXCEPTION_ID +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        
                        // Requires the ID of the associated event.
                        EXCEPTION_EVENT_ID + " INTEGER NOT NULL, " +
                        
                        // Requires a skipped occurrence date.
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
            
            // Stops the upgrade when no migration is available.
            throw new IllegalStateException(
                    "No migration defined for database version " + newVersion);
        }

        // Deletes the existing tables and recreates them for database version 4.
        if (oldVersion < 4) {
            
            // Logs the database rebuild and version numbers.
            Log.w(TAG, "Rebuilding pre-release database from version "
                    + oldVersion + " to " + newVersion);

            // Drops skipped occurrence records first.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXCEPTIONS);
            
            // Drops recurrence records before their parent events.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECURRENCE);
            
            // Drops saved events.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
            
            // Drops user accounts. Existing data is not preserved.
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            
            // Recreates the tables using the current schema.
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

        // Checks for missing account information.
        if (username == null || username.trim().isEmpty()
                || password == null || phoneNumber == null) {
            
            // Rejects the account when required information is missing.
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
                    TABLE_USERS,
                    
                    // Retrieves only the user ID for the duplicate check.
                    new String[]{USER_ID},
                    
                    // Matches usernames without considering capitalization.
                    USERNAME + " = ? COLLATE NOCASE",
                    
                    // Supplies the username separately from the SQL condition.
                    new String[]{cleanUsername},
                    null,
                    null,
                    null)) {

                // Checks whether the query returned an existing account.
                if (cursor.moveToFirst()) {
                    
                    // Rejects the duplicate username.
                    return false;
                }
            }

            // Prepares the username, password, and phone number for the new account.
            ContentValues values = new ContentValues();

            // Stores the trimmed username.
            values.put(USERNAME, cleanUsername);
            
            // Stores the password as provided without hashing.
            values.put(PASSWORD, password);
            
            // Stores the supplied phone number.
            values.put(PHONE_NUMBER, phoneNumber);

            // Inserts the new account into the database without allowing duplicate usernames.
            long result = db.insertWithOnConflict(
                    TABLE_USERS,
                    null,
                    values,
                    
                    // Ignores inserts that violate a database constraint.
                    SQLiteDatabase.CONFLICT_IGNORE
            );

            // Checks whether the insert failed.
            if (result == -1) {
                
                // Reports that the account was not created.
                return false;
            }

            // Marks the transaction as successful after the account is created.
            db.setTransactionSuccessful();
            
            // Reports successful account creation.
            return true;

        // Logs any database errors and returns false if the account cannot be created.
        } catch (SQLException ex) {

            // Records the database error in the log.
            Log.e(TAG, "Account creation failed", ex);
            
            // Reports unsuccessful account creation.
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

        // Checks for a missing or blank username.
        if (username == null || username.trim().isEmpty()) {
            
            // Returns false without querying an invalid username.
            return false;
        }

        // Searches the database for a matching username, ignoring capitalization.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                
                // Retrieves only the user ID.
                new String[]{USER_ID},
                
                // Uses a case-insensitive username comparison.
                USERNAME + " = ? COLLATE NOCASE",
                
                // Supplies the trimmed username as a query parameter.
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
            
            // Rejects incomplete login information.
            return false;
        }

        // Searches the database for an account with the matching username and password.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
               
                // Retrieves only the ID of a matching account.
                new String[]{USER_ID},
                
                // Matches the username without considering capitalization.
                USERNAME + " = ? COLLATE NOCASE AND " +
                        
                        // Requires the password to match exactly.
                        PASSWORD + " = ?",
                
                // Supplies both login values as query parameters.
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

        // Checks whether a username was provided.
        if (username == null) {
            
            // Returns the missing-user value without querying.
            return -1;
        }

        // Searches the database for the user ID associated with the username.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                
                // Retrieves only the user ID column.
                new String[]{USER_ID},
                USERNAME + " = ? COLLATE NOCASE",
                
                // Supplies the trimmed username for the lookup.
                new String[]{username.trim()},
                null,
                null,
                null)) {

            // Returns the matching user ID, or -1 if the username was not found.
            return cursor.moveToFirst()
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

        // Checks whether a username was provided.
        if (username == null) {
            
            // Returns an empty phone number when the username is missing.
            return "";
        }

        // Searches the database for the phone number associated with the username.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                
                // Retrieves only the phone number column.
                new String[]{PHONE_NUMBER},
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
                
                // Limits the duplicate check to the current user.
                EVENT_USER_ID + " = ? AND " +
                
                // Matches the event name.
                EVENT_NAME + " = ? AND " +
                
                // Matches the event date.
                EVENT_DATE + " = ? AND " +
                
                // Matches the event time.
                EVENT_TIME + " = ?";

        // Adds the user ID, event name, date, and time to the query values.
        List<String> args = new ArrayList<>();

        // Adds the user ID as the first query parameter.
        args.add(String.valueOf(userId));
        
        // Adds the event name to the query parameters.
        args.add(name);
        
        // Adds the event date to the query parameters.
        args.add(date);
        
        // Adds the event time to the query parameters.
        args.add(time);

        // Excludes the current event ID when checking for duplicates during editing.
        if (excludedEventId != -1) {

            // Adds a condition to exclude the event being edited.
            selection += " AND " + EVENT_ID + " != ?";
            
            // Adds the excluded event ID to the parameter list.
            args.add(String.valueOf(excludedEventId));
        }

        // Searches the database for an event that matches the specified information.
        try (Cursor cursor = db.query(
                TABLE_EVENTS,
                
                // Retrieves only the ID of a matching event.
                new String[]{EVENT_ID},
                selection,
                
                // Converts the list into the array required by the query.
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
                TABLE_EVENTS,
                null,
                
                // Limits the results to events owned by the user.
                EVENT_USER_ID + " = ?",
                
                // Supplies the user ID as a query parameter.
                new String[]{String.valueOf(userId)},
                null,
                null,
                
                // Sorts the stored date and time strings in ascending order.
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
                TABLE_EVENTS,
                null,
                
                // Requires both the owner ID and event ID to match.
                EVENT_USER_ID + " = ? AND " + EVENT_ID + " = ?",
                new String[]{
                        
                        // Supplies the owner ID.
                        String.valueOf(userId),
                        
                        // Supplies the selected event ID.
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
                TABLE_EVENTS,
                
                // Limits deletion to the specified event and owner.
                EVENT_USER_ID + " = ? AND " + EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(eventId)
                }
        // Returns true when at least one record was deleted.
        ) > 0;
    }

    /**
     * Stores the frequency and optional end date of a recurring event.
     * The end date uses yyyy-MM-dd format, or null if no end date is set.
     */
    public static class Recurrence {

        // Stores the saved repeat frequency.
        public final String frequency;
        
        // Stores the optional repeat end date.
        public final String endDate;

        /**
         * Creates a recurrence record with a frequency and optional end date.
         * @param frequency how often the event repeats
         * @param endDate the recurrence end date, or null if no end date is set
         */
        public Recurrence(String frequency, String endDate) {
            
            // Assigns the supplied frequency to the record.
            this.frequency = frequency;
            
            // Assigns the supplied end date to the record.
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
                TABLE_EVENTS,
                
                // Retrieves only the event start date.
                new String[]{EVENT_DATE},
                
                // Checks the event ID and owner together.
                EVENT_ID + " = ? AND " + EVENT_USER_ID + " = ?",
                new String[]{
                        String.valueOf(eventId),
                        String.valueOf(userId)
                },
                null,
                null,
                null)) {

            // Returns the event's start date if found, or null if no matching event exists.
            return cursor.moveToFirst()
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

            // Rejects missing recurrence frequencies.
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

            // Rejects dates that could not be parsed.
            throw new IllegalArgumentException(
                    "Invalid event start date."
            );
        }

        // Prepares the validated recurrence frequency for database storage.
        ContentValues values = new ContentValues();

        // Stores the normalized frequency.
        values.put(RECURRENCE_FREQUENCY, normalized);

        // Allows recurring events to have an optional end date.
        if (endDate == null || endDate.trim().isEmpty()) {

            // Stores a database null when no end date is provided.
            values.putNull(RECURRENCE_END_DATE);

        } else {

            // Attempts to parse the supplied end date.
            Date end =
                    RecurrenceCalculator.tryParseDate(endDate);

            // Verifies that the end date is valid and does not come before the start date.
            if (end == null || end.before(start)) {

                // Rejects an invalid or earlier end date.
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
                
                // Selects the repeat frequency from the recurrence table.
                "SELECT r." + RECURRENCE_FREQUENCY +
                
                // Includes the optional repeat end date.
                ", r." + RECURRENCE_END_DATE +
                " FROM " + TABLE_RECURRENCE + " r" +
                
                // Joins the recurrence record to its parent event.
                " JOIN " + TABLE_EVENTS + " e ON " +
                "r." + RECURRENCE_EVENT_ID +
                " = e." + EVENT_ID +
                
                // Limits the results to the selected event.
                " WHERE e." + EVENT_ID + " = ?" +
                
                // Requires the event to belong to the current user.
                " AND e." + EVENT_USER_ID + " = ?";

        // Runs the SQL query and automatically closes the cursor afterward.
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql,
                new String[]{
                        
                        // Supplies the selected event ID.
                        String.valueOf(eventId),
                        
                        // Supplies the current user ID.
                        String.valueOf(userId)
                })) {

            // Returns null if no recurrence settings are found for the event.
            if (!cursor.moveToFirst()) {
                return null;
            }

            // Returns the event's recurrence frequency and optional end date.
            return new Recurrence(
                    
                    // Reads the saved frequency.
                    cursor.getString(0),
                    
                    // Reads the saved end date.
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
                TABLE_EXCEPTIONS,
                
                // Matches skipped dates belonging to the specified event.
                EXCEPTION_EVENT_ID + " = ?",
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

        // Opens the database for writing the skipped date.
        SQLiteDatabase db = getWritableDatabase();

        // Verifies that the event belongs to the user and has recurrence settings.
        // Retrieves the start date only if the user owns the event.
        String start = getOwnedEventDate(db, userId, eventId);
        
        // Retrieves the event's repeat settings.
        Recurrence recurrence = getRecurrence(userId, eventId);

        // Returns false if the event is not found or does not have recurrence settings.
        if (start == null || recurrence == null) {
            return false;
        }

        // Converts the event's start date and skipped date into Date objects for validation.
        // Parses the original series start date.
        Date startDate =
                RecurrenceCalculator.tryParseDate(start);

        // Parses the occurrence date to skip.
        Date target =
                RecurrenceCalculator.tryParseDate(exceptionDate);

        // Returns false if either date is invalid.
        if (startDate == null || target == null) {
            
            // Stops when either date cannot be parsed.
            return false;
        }

        // Verifies that the skipped date matches the event's recurrence schedule.
        if (!RecurrenceCalculator.isOccurrence(
                startDate,
                target,
                recurrence.frequency)) {

            // Rejects dates that are not part of the repeat schedule.
            return false;
        }

        // Verifies that the skipped date does not fall after the recurrence end date.
        if (recurrence.endDate != null) {

            // Parses the saved recurrence end date.
            Date end =
                    RecurrenceCalculator.tryParseDate(
                            recurrence.endDate
                    );

            // Checks whether the end date is invalid or the target is too late.
            if (end == null || target.after(end)) {
                
                // Rejects the skipped date when it falls outside the allowed schedule.
                return false;
            }
        }

        // Prepares the event ID and skipped date for database storage.
        ContentValues values = new ContentValues();

        // Links the skipped date to the event.
        values.put(EXCEPTION_EVENT_ID, eventId);

        // Stores the skipped date in a consistent format.
        values.put(
                EXCEPTION_DATE,
                RecurrenceCalculator.isoDate(target)
        );

        // Saves the skipped date while preventing duplicate entries.
        return db.insertWithOnConflict(
                TABLE_EXCEPTIONS,
                null,
                values,
                
                // Ignores duplicate skipped dates.
                SQLiteDatabase.CONFLICT_IGNORE
        
        // Reports whether the skipped date was inserted.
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
                
                // Selects the skipped date column.
                "SELECT x." + EXCEPTION_DATE +
                " FROM " + TABLE_EXCEPTIONS + " x" +
                
                // Joins skipped dates to their parent event.
                " JOIN " + TABLE_EVENTS + " e ON " +
                "x." + EXCEPTION_EVENT_ID +
                " = e." + EVENT_ID +
                
                // Limits the results to the selected event.
                " WHERE e." + EVENT_ID + " = ?" +
                
                // Requires the event to belong to the user.
                " AND e." + EVENT_USER_ID + " = ?" +
                
                // Returns skipped dates in ascending order.
                " ORDER BY x." + EXCEPTION_DATE + " ASC";

        // Runs the query and closes the cursor when finished.
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql,
                new String[]{
                        String.valueOf(eventId),
                        String.valueOf(userId)
                })) {

            // Adds each skipped date found in the database to the list.
            while (cursor.moveToNext()) {
                
                // Adds the date from the current row to the list.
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

            // Rejects invalid IDs or missing event information.
            return -1;
        }

        // Validates the event's start date before converting it to a consistent format.
        Date parsedStart =
                RecurrenceCalculator.tryParseDate(date);

        // Checks whether the start date could be parsed.
        if (parsedStart == null) {
            
            // Stops saving if the start date is invalid.
            return -1;
        }

        // Converts the start date to the database date format.
        String isoStart =
                RecurrenceCalculator.isoDate(parsedStart);

        // Leave recurrence settings empty for one-time events.
        ContentValues newRecurrenceValues = null;

        // Validates and prepares recurrence settings if the event repeats.
        try {

            // Checks whether the event has a repeat frequency.
            if (frequency != null) {

                // Prepares validated repeat settings before opening the transaction.
                newRecurrenceValues = recurrenceValues(
                        isoStart,
                        frequency,
                        endDate
                );
            }

        // Handles invalid recurrence settings.
        } catch (IllegalArgumentException ex) {
            
            // Stops saving when recurrence validation fails.
            return -1;
        }

        // Opens the database for writing event information.
        SQLiteDatabase db = getWritableDatabase();

        // Saves the event and recurrence settings together so changes can be rolled back if needed.
        db.beginTransaction();

        try {

            // Keeps the event ID until a new ID is generated if needed.
            int savedEventId = eventId;
            
            // Stores the previous start date for later comparison.
            String previousStart = null;

            // Verifies ownership before updating an existing event.
            if (eventId != -1) {

                // Retrieves the existing start date while checking ownership.
                previousStart = getOwnedEventDate(
                        db,
                        userId,
                        eventId
                );

                // Checks whether the event was found for this user.
                if (previousStart == null) {
                    
                    // Stops the update if ownership cannot be verified.
                    return -1;
                }
            }

            // Prevents the creation of a duplicate event with the same name, date, and time.
            if (duplicateExists(
                    db,
                    userId,
                    eventId,
                    name.trim(),
                    isoStart,
                    time.trim())) {

                // Stops saving when a duplicate event is found.
                return -1;
            }

            // Prepares the event information for database storage.
            ContentValues eventValues = new ContentValues();

            // Stores the event name without extra whitespace.
            eventValues.put(EVENT_NAME, name.trim());
            
            // Stores the normalized start date.
            eventValues.put(EVENT_DATE, isoStart);
            
            // Stores the event time without extra whitespace.
            eventValues.put(EVENT_TIME, time.trim());

            // Stores an empty string when no details are provided.
            eventValues.put(
                    EVENT_DETAILS,
                    details == null ? "" : details
            );

            // Creates a new event and use its generated ID for the recurrence settings.
            if (eventId == -1) {

                // Links the new event to its owner.
                eventValues.put(EVENT_USER_ID, userId);

                // Inserts the event and retrieves its generated ID.
                long inserted = db.insertOrThrow(
                        TABLE_EVENTS,
                        null,
                        eventValues
                );

                // Verifies that the new event was created with a valid ID.
                if (inserted <= 0 ||
                        inserted > Integer.MAX_VALUE) {

                    // Stops saving if the generated ID is outside the valid range.
                    return -1;
                }

                // Converts the generated ID to an integer after checking its range.
                savedEventId = (int) inserted;

            } else {

                // Updates the existing event only if it belongs to the user.
                int updated = db.update(
                        TABLE_EVENTS,
                        
                        // Supplies the updated event values.
                        eventValues,
                        
                        // Matches the event ID and owner ID.
                        EVENT_ID + " = ? AND " +
                                EVENT_USER_ID + " = ?",
                        new String[]{
                                String.valueOf(eventId),
                                String.valueOf(userId)
                        }
                );

                // Returns -1 if the existing event was not updated.
                if (updated != 1) {
                    return -1;
                }
            }

            // Retrieves the existing recurrence settings to determine if the event already repeats.
            // Stores the previous frequency for comparison.
            String previousFrequency = null;
            
            // Tracks whether recurrence settings already exist.
            boolean hadRecurrence = false;

            // Queries the recurrence table for the saved event.
            try (Cursor cursor = db.query(
                    TABLE_RECURRENCE,
                    // Retrieves only the existing repeat frequency.
                    new String[]{RECURRENCE_FREQUENCY},
                    RECURRENCE_EVENT_ID + " = ?",
                    new String[]{String.valueOf(savedEventId)},
                    null,
                    null,
                    null)) {

                // Records the existing recurrence frequency if one is found
                if (cursor.moveToFirst()) {

                    // Records that the event already has recurrence settings.
                    hadRecurrence = true;
                    
                    // Stores the existing frequency for comparison.
                    previousFrequency = cursor.getString(0);
                }
            }

            // Removes any existing recurrence settings and skipped dates for one-time events.
            if (newRecurrenceValues == null) {

                // Clears skipped dates that no longer apply to a one-time event.
                deleteAllExceptions(db, savedEventId);

                // Deletes the repeat settings for the saved event.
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

                    // Updates the existing recurrence record.
                    int updated = db.update(
                            TABLE_RECURRENCE,
                            newRecurrenceValues,
                            RECURRENCE_EVENT_ID + " = ?",
                            new String[]{
                                    String.valueOf(savedEventId)
                            }
                    );

                    // Returns -1 if the recurrence settings were not updated.
                    if (updated != 1) {
                        
                        // Stops the transaction when the recurrence update fails.
                        return -1;
                    }

                } else {

                    // Links the new recurrence settings to the saved event.
                    newRecurrenceValues.put(
                            RECURRENCE_EVENT_ID,
                            savedEventId
                    );

                    // Inserts a new recurrence record for the event.
                    db.insertOrThrow(
                            TABLE_RECURRENCE,
                            null,
                            newRecurrenceValues
                    );
                }

                // Compares the dates in the same format to check if the start date changed.
                // Parses the previous start date for comparison.
                Date oldStart =
                        RecurrenceCalculator.tryParseDate(previousStart);

                // Tracks whether the original start date differs from the new date.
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

                    // Clears skipped dates from the previous schedule.
                    deleteAllExceptions(db, savedEventId);

                // Checks whether the updated series has an end date.
                } else if (newEnd != null) {

                    // Removes skipped dates that fall after the new recurrence end date.
                    db.delete(
                            TABLE_EXCEPTIONS,
                            
                            // Limits deletion to skipped dates for the saved event.
                            EXCEPTION_EVENT_ID + " = ? AND " +
                                    
                                    // Matches skipped dates after the new end date.
                                    EXCEPTION_DATE + " > ?",
                            new String[]{
                                    String.valueOf(savedEventId),
                                    newEnd
                            }
                    );
                }
            }

            // Commits only after both the event and recurrence changes succeed.
            db.setTransactionSuccessful();
            
            // Returns the ID of the successfully saved event.
            return savedEventId;

        // Logs any errors that prevent the event and recurrence settings from being saved.
        } catch (SQLException | IllegalArgumentException ex) {

            // Records the save error in the application log.
            Log.e(
                    TAG,
                    "Event and recurrence save failed",
                    ex
            );

            // Reports that the event could not be saved.
            return -1;

        // Ends the transaction, committing successful changes or rolling back failed ones.
        } finally {

            // Closes the transaction even if an earlier step failed.
            db.endTransaction();
        }
    }
}