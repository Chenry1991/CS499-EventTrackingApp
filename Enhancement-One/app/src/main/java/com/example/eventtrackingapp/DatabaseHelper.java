package com.example.eventtrackingapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Manages the SQLite database for user accounts, events,
 * recurring schedules, and skipped occurrences.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database configuration and version information.
    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "event_tracker.db";
    private static final int DATABASE_VERSION = 4;
    private static final int LAST_MIGRATED_VERSION = 4;

    // User account table and column names.
    private static final String TABLE_USERS = "Users";
    private static final String USER_ID = "User_ID";
    private static final String USERNAME = "Username";
    private static final String PASSWORD = "Password";
    private static final String PHONE_NUMBER = "Phone_Number";

    // Event table and column names.
    private static final String TABLE_EVENTS = "Events";
    private static final String EVENT_ID = "Event_ID";
    private static final String EVENT_USER_ID = "User_ID";
    private static final String EVENT_NAME = "Event_Name";
    private static final String EVENT_DATE = "Event_Date";
    private static final String EVENT_TIME = "Event_Time";
    private static final String EVENT_DETAILS = "Event_Details";

    // Recurrence table and column names.
    private static final String TABLE_RECURRENCE = "EventRecurrence";
    private static final String RECURRENCE_ID = "Recurrence_ID";
    private static final String RECURRENCE_EVENT_ID = "Event_ID";
    private static final String RECURRENCE_FREQUENCY = "Frequency";
    private static final String RECURRENCE_END_DATE = "End_Date";

    // Exception table and column names.
    private static final String TABLE_EXCEPTIONS = "EventExceptions";
    private static final String EXCEPTION_ID = "Exception_ID";
    private static final String EXCEPTION_EVENT_ID = "Event_ID";
    private static final String EXCEPTION_DATE = "Exception_Date";

    /**
     * Creates the database helper for the application.
     * @param context the application context used to access the database
     */
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Enables foreign-key enforcement so that deleting an event
     * also removes its recurrence settings.
     * @param db the database being configured
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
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
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        USERNAME + " TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        PASSWORD + " TEXT NOT NULL, " +
                        PHONE_NUMBER + " TEXT)"
        );

        // Keeps each event linked to the user who created it.
        db.execSQL(
                "CREATE TABLE " + TABLE_EVENTS + " (" +
                        EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        EVENT_USER_ID + " INTEGER, " +
                        EVENT_NAME + " TEXT, " +
                        EVENT_DATE + " TEXT, " +
                        EVENT_TIME + " TEXT, " +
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
                        RECURRENCE_ID +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        RECURRENCE_EVENT_ID +
                        " INTEGER NOT NULL UNIQUE, " +
                        RECURRENCE_FREQUENCY +
                        " TEXT NOT NULL CHECK (" +
                        RECURRENCE_FREQUENCY +
                        " IN ('DAILY','WEEKLY','MONTHLY')), " +
                        RECURRENCE_END_DATE + " TEXT, " +
                        "FOREIGN KEY(" + RECURRENCE_EVENT_ID +
                        ") REFERENCES " + TABLE_EVENTS +
                        "(" + EVENT_ID + ") ON DELETE CASCADE)"
        );

        // Prevents the same occurrence from being skipped more than once.
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_EXCEPTIONS + " (" +
                        EXCEPTION_ID +
                        " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        EXCEPTION_EVENT_ID + " INTEGER NOT NULL, " +
                        EXCEPTION_DATE + " TEXT NOT NULL, " +
                        "UNIQUE(" + EXCEPTION_EVENT_ID + ", " +
                        EXCEPTION_DATE + "), " +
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
            throw new IllegalStateException(
                    "No migration defined for database version " + newVersion);
        }

        // Deletes the existing tables and recreates them for database version 4.
        if (oldVersion < 4) {
            Log.w(TAG, "Rebuilding pre-release database from version "
                    + oldVersion + " to " + newVersion);

            db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXCEPTIONS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECURRENCE);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            onCreate(db);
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

        if (username == null || username.trim().isEmpty()
                || password == null || phoneNumber == null) {
            return false;
        }

        // Removes extra spaces from the username before checking and saving it.
        String cleanUsername = username.trim();

        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();

        try {

            // Checks whether the username already exists before creating the account.
            try (Cursor cursor = db.query(
                    TABLE_USERS,
                    new String[]{USER_ID},
                    USERNAME + " = ? COLLATE NOCASE",
                    new String[]{cleanUsername},
                    null,
                    null,
                    null)) {

                if (cursor.moveToFirst()) {
                    return false;
                }
            }

            // Prepares the username, password, and phone number for the new account.
            ContentValues values = new ContentValues();

            values.put(USERNAME, cleanUsername);
            values.put(PASSWORD, password);
            values.put(PHONE_NUMBER, phoneNumber);

            // Inserts the new account into the database without allowing duplicate usernames.
            long result = db.insertWithOnConflict(
                    TABLE_USERS,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_IGNORE
            );

            if (result == -1) {
                return false;
            }

            // Marks the transaction as successful after the account is created.
            db.setTransactionSuccessful();
            return true;

        // Logs any database errors and returns false if the account cannot be created.
        } catch (SQLException ex) {

            Log.e(TAG, "Account creation failed", ex);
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

        if (username == null || username.trim().isEmpty()) {
            return false;
        }

        // Searches the database for a matching username, ignoring capitalization.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                new String[]{USER_ID},
                USERNAME + " = ? COLLATE NOCASE",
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

        if (username == null || password == null) {
            return false;
        }

        // Searches the database for an account with the matching username and password.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                new String[]{USER_ID},
                USERNAME + " = ? COLLATE NOCASE AND " +
                        PASSWORD + " = ?",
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

        if (username == null) {
            return -1;
        }

        // Searches the database for the user ID associated with the username.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                new String[]{USER_ID},
                USERNAME + " = ? COLLATE NOCASE",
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

        if (username == null) {
            return "";
        }

        // Searches the database for the phone number associated with the username.
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS,
                new String[]{PHONE_NUMBER},
                USERNAME + " = ? COLLATE NOCASE",
                new String[]{username.trim()},
                null,
                null,
                null)) {

            // Returns an empty string if no matching user was found.
            if (!cursor.moveToFirst()) {
                return "";
            }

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
                EVENT_USER_ID + " = ? AND " +
                EVENT_NAME + " = ? AND " +
                EVENT_DATE + " = ? AND " +
                EVENT_TIME + " = ?";

        // Adds the user ID, event name, date, and time to the query values.
        List<String> args = new ArrayList<>();

        args.add(String.valueOf(userId));
        args.add(name);
        args.add(date);
        args.add(time);

        // Excludes the current event ID when checking for duplicates during editing.
        if (excludedEventId != -1) {

            selection += " AND " + EVENT_ID + " != ?";
            args.add(String.valueOf(excludedEventId));
        }

        // Searches the database for an event that matches the specified information.
        try (Cursor cursor = db.query(
                TABLE_EVENTS,
                new String[]{EVENT_ID},
                selection,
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
                EVENT_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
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
                EVENT_USER_ID + " = ? AND " + EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(userId),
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
                EVENT_USER_ID + " = ? AND " + EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(eventId)
                }
        ) > 0;
    }

    /**
     * Stores the frequency and optional end date of a recurring event.
     * The end date uses yyyy-MM-dd format, or null if no end date is set.
     */
    public static class Recurrence {

        public final String frequency;
        public final String endDate;

        /**
         * Creates a recurrence record with a frequency and optional end date.
         * @param frequency how often the event repeats
         * @param endDate the recurrence end date, or null if no end date is set
         */
        public Recurrence(String frequency, String endDate) {
            this.frequency = frequency;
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
                new String[]{EVENT_DATE},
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

        if (frequency == null) {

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

            throw new IllegalArgumentException(
                    "Invalid recurrence frequency."
            );
        }

        // Converts the event's start date into a Date object for validation.
        Date start =
                RecurrenceCalculator.tryParseDate(startDate);

        // Rejects the start date if it could not be converted into a valid date.
        if (start == null) {

            throw new IllegalArgumentException(
                    "Invalid event start date."
            );
        }

        // Prepares the validated recurrence frequency for database storage.
        ContentValues values = new ContentValues();

        values.put(RECURRENCE_FREQUENCY, normalized);

        // Allows recurring events to have an optional end date.
        if (endDate == null || endDate.trim().isEmpty()) {

            values.putNull(RECURRENCE_END_DATE);

        } else {

            Date end =
                    RecurrenceCalculator.tryParseDate(endDate);

            // Verifies that the end date is valid and does not come before the start date.
            if (end == null || end.before(start)) {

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
                "SELECT r." + RECURRENCE_FREQUENCY +
                ", r." + RECURRENCE_END_DATE +
                " FROM " + TABLE_RECURRENCE + " r" +
                " JOIN " + TABLE_EVENTS + " e ON " +
                "r." + RECURRENCE_EVENT_ID +
                " = e." + EVENT_ID +
                " WHERE e." + EVENT_ID + " = ?" +
                " AND e." + EVENT_USER_ID + " = ?";

        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql,
                new String[]{
                        String.valueOf(eventId),
                        String.valueOf(userId)
                })) {

            // Returns null if no recurrence settings are found for the event.
            if (!cursor.moveToFirst()) {
                return null;
            }

            // Returns the event's recurrence frequency and optional end date.
            return new Recurrence(
                    cursor.getString(0),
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

        SQLiteDatabase db = getWritableDatabase();

        // Verifies that the event belongs to the user and has recurrence settings.
        String start = getOwnedEventDate(db, userId, eventId);
        Recurrence recurrence = getRecurrence(userId, eventId);

        // Returns false if the event is not found or does not have recurrence settings.
        if (start == null || recurrence == null) {
            return false;
        }

        // Converts the event's start date and skipped date into Date objects for validation.
        Date startDate =
                RecurrenceCalculator.tryParseDate(start);

        Date target =
                RecurrenceCalculator.tryParseDate(exceptionDate);

        // Returns false if either date is invalid.
        if (startDate == null || target == null) {
            return false;
        }

        // Verifies that the skipped date matches the event's recurrence schedule.
        if (!RecurrenceCalculator.isOccurrence(
                startDate,
                target,
                recurrence.frequency)) {

            return false;
        }

        // Verifies that the skipped date does not fall after the recurrence end date.
        if (recurrence.endDate != null) {

            Date end =
                    RecurrenceCalculator.tryParseDate(
                            recurrence.endDate
                    );

            if (end == null || target.after(end)) {
                return false;
            }
        }

        // Prepares the event ID and skipped date for database storage.
        ContentValues values = new ContentValues();

        values.put(EXCEPTION_EVENT_ID, eventId);

        values.put(
                EXCEPTION_DATE,
                RecurrenceCalculator.isoDate(target)
        );

        // Saves the skipped date while preventing duplicate entries.
        return db.insertWithOnConflict(
                TABLE_EXCEPTIONS,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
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

        List<String> dates = new ArrayList<>();

        // Retrieves skipped dates only for an event owned by the user.
        String sql =
                "SELECT x." + EXCEPTION_DATE +
                " FROM " + TABLE_EXCEPTIONS + " x" +
                " JOIN " + TABLE_EVENTS + " e ON " +
                "x." + EXCEPTION_EVENT_ID +
                " = e." + EVENT_ID +
                " WHERE e." + EVENT_ID + " = ?" +
                " AND e." + EVENT_USER_ID + " = ?" +
                " ORDER BY x." + EXCEPTION_DATE + " ASC";

        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql,
                new String[]{
                        String.valueOf(eventId),
                        String.valueOf(userId)
                })) {

            // Adds each skipped date found in the database to the list.
            while (cursor.moveToNext()) {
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

            return -1;
        }

        // Validates the event's start date before converting it to a consistent format.
        Date parsedStart =
                RecurrenceCalculator.tryParseDate(date);

        if (parsedStart == null) {
            return -1;
        }

        String isoStart =
                RecurrenceCalculator.isoDate(parsedStart);

        // Leave recurrence settings empty for one-time events.
        ContentValues newRecurrenceValues = null;

        // Validates and prepares recurrence settings if the event repeats.
        try {

            if (frequency != null) {

                newRecurrenceValues = recurrenceValues(
                        isoStart,
                        frequency,
                        endDate
                );
            }

        } catch (IllegalArgumentException ex) {
            return -1;
        }

        SQLiteDatabase db = getWritableDatabase();

        // Saves the event and recurrence settings together so changes can be rolled back if needed.
        db.beginTransaction();

        try {

            int savedEventId = eventId;
            String previousStart = null;

            // Verifies ownership before updating an existing event.
            if (eventId != -1) {

                previousStart = getOwnedEventDate(
                        db,
                        userId,
                        eventId
                );

                if (previousStart == null) {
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

                return -1;
            }

            // Prepares the event information for database storage.
            ContentValues eventValues = new ContentValues();

            eventValues.put(EVENT_NAME, name.trim());
            eventValues.put(EVENT_DATE, isoStart);
            eventValues.put(EVENT_TIME, time.trim());

            eventValues.put(
                    EVENT_DETAILS,
                    details == null ? "" : details
            );

            // Creates a new event and use its generated ID for the recurrence settings.
            if (eventId == -1) {

                eventValues.put(EVENT_USER_ID, userId);

                long inserted = db.insertOrThrow(
                        TABLE_EVENTS,
                        null,
                        eventValues
                );

                // Verifies that the new event was created with a valid ID.
                if (inserted <= 0 ||
                        inserted > Integer.MAX_VALUE) {

                    return -1;
                }

                savedEventId = (int) inserted;

            } else {

                // Updates the existing event only if it belongs to the user.
                int updated = db.update(
                        TABLE_EVENTS,
                        eventValues,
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
            String previousFrequency = null;
            boolean hadRecurrence = false;

            try (Cursor cursor = db.query(
                    TABLE_RECURRENCE,
                    new String[]{RECURRENCE_FREQUENCY},
                    RECURRENCE_EVENT_ID + " = ?",
                    new String[]{String.valueOf(savedEventId)},
                    null,
                    null,
                    null)) {

                // Records the existing recurrence frequency if one is found
                if (cursor.moveToFirst()) {

                    hadRecurrence = true;
                    previousFrequency = cursor.getString(0);
                }
            }

            // Removes any existing recurrence settings and skipped dates for one-time events.
            if (newRecurrenceValues == null) {

                deleteAllExceptions(db, savedEventId);

                db.delete(
                        TABLE_RECURRENCE,
                        RECURRENCE_EVENT_ID + " = ?",
                        new String[]{String.valueOf(savedEventId)}
                );

            } else {

                // Retrieves the new recurrence frequency and optional end date.
                String newFrequency =
                        newRecurrenceValues.getAsString(
                                RECURRENCE_FREQUENCY
                        );

                String newEnd =
                        newRecurrenceValues.getAsString(
                                RECURRENCE_END_DATE
                        );

                // Updates the existing recurrence settings or creates them if they do not exist.
                if (hadRecurrence) {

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
                        return -1;
                    }

                } else {

                    // Links the new recurrence settings to the saved event.
                    newRecurrenceValues.put(
                            RECURRENCE_EVENT_ID,
                            savedEventId
                    );

                    db.insertOrThrow(
                            TABLE_RECURRENCE,
                            null,
                            newRecurrenceValues
                    );
                }

                // Compares the dates in the same format to check if the start date changed.
                Date oldStart =
                        RecurrenceCalculator.tryParseDate(previousStart);

                boolean startChanged =
                        previousStart != null &&
                        (oldStart == null ||
                         !isoStart.equals(
                                 RecurrenceCalculator.isoDate(oldStart)
                         ));

                // Checks whether the recurrence frequency has changed.
                boolean frequencyChanged =
                        hadRecurrence &&
                        !newFrequency.equals(previousFrequency);

                // Removes skipped dates if the event's start date or recurrence frequency changes.
                if (startChanged || frequencyChanged) {

                    deleteAllExceptions(db, savedEventId);

                } else if (newEnd != null) {

                    // Removes skipped dates that fall after the new recurrence end date.
                    db.delete(
                            TABLE_EXCEPTIONS,
                            EXCEPTION_EVENT_ID + " = ? AND " +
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
            return savedEventId;

        // Logs any errors that prevent the event and recurrence settings from being saved.
        } catch (SQLException | IllegalArgumentException ex) {

            Log.e(
                    TAG,
                    "Event and recurrence save failed",
                    ex
            );

            return -1;

        // Ends the transaction, committing successful changes or rolling back failed ones.
        } finally {

            db.endTransaction();
        }
    }
}