package com.example.eventtrackingapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Name and version of the database.
    private static final String DATABASE_NAME = "event_tracker.db";
    private static final int DATABASE_VERSION = 1;

    // User table and column names.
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

    // Creates the database helper.
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Adds a new user to the database.
    public boolean addUser(String username, String password, String phoneNumber) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(USERNAME, username);
        values.put(PASSWORD, password);
        values.put(PHONE_NUMBER, phoneNumber);

        long result = db.insert(TABLE_USERS, null, values);

        return result != -1;
    }

    // Checks if a username already exists in the database.
    public boolean usernameExists(String username) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        boolean exists = cursor.getCount() > 0;
        cursor.close();

        return exists;
    }

    // Checks if the username and password match a user in the database.
    public boolean checkUser(String username, String password) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                USERNAME + " = ? AND " + PASSWORD + " = ?",
                new String[]{username, password},
                null,
                null,
                null
        );

        boolean userFound = cursor.getCount() > 0;
        cursor.close();

        return userFound;
    }

    // Gets the ID of a user using their username.
    public int getUserId(String username) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{USER_ID},
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        int userId = -1;

        if (cursor.moveToFirst()) {
            int idIndex = cursor.getColumnIndex(USER_ID);
            userId = cursor.getInt(idIndex);
        }

        cursor.close();

        return userId;
    }

    // Gets the phone number for a user.
    public String getPhoneNumber(String username) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{PHONE_NUMBER},
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        String phoneNumber = "";

        if (cursor.moveToFirst()) {
            int phoneIndex = cursor.getColumnIndex(PHONE_NUMBER);
            phoneNumber = cursor.getString(phoneIndex);
        }

        cursor.close();

        return phoneNumber;
    }

    // Adds a new event for a specific user.
    public boolean addEvent(int userId, String name, String date,
                            String time, String details) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(EVENT_USER_ID, userId);
        values.put(EVENT_NAME, name);
        values.put(EVENT_DATE, date);
        values.put(EVENT_TIME, time);
        values.put(EVENT_DETAILS, details);

        long result = db.insert(TABLE_EVENTS, null, values);

        return result != -1;
    }

    // Checks if the same event already exists for a specific user.
    public boolean eventExists(int userId, String name, String date, String time) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_EVENTS,
                null,
                EVENT_USER_ID + " = ? AND " +
                        EVENT_NAME + " = ? AND " +
                        EVENT_DATE + " = ? AND " +
                        EVENT_TIME + " = ?",
                new String[]{
                        String.valueOf(userId),
                        name,
                        date,
                        time
                },
                null,
                null,
                null
        );

        boolean exists = cursor.getCount() > 0;
        cursor.close();

        return exists;
    }

    // Checks for a duplicate event when an existing event is being edited.
    public boolean eventExistsForEdit(int userId, int eventId,
                                      String name, String date, String time) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_EVENTS,
                null,
                EVENT_USER_ID + " = ? AND " +
                        EVENT_NAME + " = ? AND " +
                        EVENT_DATE + " = ? AND " +
                        EVENT_TIME + " = ? AND " +
                        EVENT_ID + " != ?",
                new String[]{
                        String.valueOf(userId),
                        name,
                        date,
                        time,
                        String.valueOf(eventId)
                },
                null,
                null,
                null
        );

        boolean exists = cursor.getCount() > 0;
        cursor.close();

        return exists;
    }

    // Gets all events belonging to a specific user.
    public Cursor getAllEvents(int userId) {

        SQLiteDatabase db = this.getReadableDatabase();

        return db.query(
                TABLE_EVENTS,
                null,
                EVENT_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                EVENT_DATE + " ASC, " + EVENT_TIME + " ASC"
        );
    }

    // Gets one event belonging to a specific user.
    public Cursor getEvent(int userId, int eventId) {

        SQLiteDatabase db = this.getReadableDatabase();

        return db.query(
                TABLE_EVENTS,
                null,
                EVENT_USER_ID + " = ? AND " +
                        EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(eventId)
                },
                null,
                null,
                null
        );
    }

    // Updates an existing event belonging to a specific user.
    public boolean updateEvent(int userId, int eventId,
                               String name, String date,
                               String time, String details) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(EVENT_NAME, name);
        values.put(EVENT_DATE, date);
        values.put(EVENT_TIME, time);
        values.put(EVENT_DETAILS, details);

        int result = db.update(
                TABLE_EVENTS,
                values,
                EVENT_USER_ID + " = ? AND " +
                        EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(eventId)
                }
        );

        return result > 0;
    }

    // Deletes an event belonging to a specific user.
    public boolean deleteEvent(int userId, int eventId) {

        SQLiteDatabase db = this.getWritableDatabase();

        int result = db.delete(
                TABLE_EVENTS,
                EVENT_USER_ID + " = ? AND " +
                        EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(userId),
                        String.valueOf(eventId)
                }
        );

        return result > 0;
    }

    // Creates the tables when the database is first created.
    @Override
    public void onCreate(SQLiteDatabase db) {

        // Creates the table that stores user login information.
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                USERNAME + " TEXT, " +
                PASSWORD + " TEXT, " +
                PHONE_NUMBER + " TEXT)";

        db.execSQL(createUsersTable);

        // Creates the table that stores event information.
        String createEventsTable = "CREATE TABLE " + TABLE_EVENTS + " (" +
                EVENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                EVENT_USER_ID + " INTEGER, " +
                EVENT_NAME + " TEXT, " +
                EVENT_DATE + " TEXT, " +
                EVENT_TIME + " TEXT, " +
                EVENT_DETAILS + " TEXT)";

        db.execSQL(createEventsTable);
    }

    // Recreates the tables if the database version changes.
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);

        onCreate(db);
    }
}