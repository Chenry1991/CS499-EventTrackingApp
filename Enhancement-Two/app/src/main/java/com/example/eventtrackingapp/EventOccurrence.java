package com.example.eventtrackingapp;

/**
 * Represents an event occurrence displayed in the event list.
 * Recurring occurrences share the original event ID.
 * Generated occurrences are not stored as separate database records.
 */
public class EventOccurrence {

    // Stores the information associated with an event occurrence.
    // Uses final fields to prevent the values from changing after creation.

    // Stores the original event's database ID.
    // Multiple occurrences of a recurring event share this ID.
    private final int eventId;

    // Stores the name of the event.
    private final String name;

    // Stores the date associated with the occurrence.
    private final String date;

    // Stores the scheduled time of the event.
    private final String time;

    // Stores how often the event repeats.
    // A null value represents a one-time event.
    private final String frequency;

    // Identifies whether the card represents the entire recurring series.
    private final boolean seriesFallback;

    /**
     * Creates an event occurrence for display.
     * @param eventId the original event's database ID
     * @param name the event name
     * @param date the occurrence date
     * @param time the event time
     * @param frequency the recurrence frequency, or null for one-time events
     */
    public EventOccurrence(
            int eventId,
            String name,
            String date,
            String time,
            String frequency) {

        // Calls the other constructor to initialize the event information.
        // Sets the fallback indicator to false for a regular occurrence.
        this(eventId, name, date, time, frequency, false);
    }

    /**
     * Creates an event occurrence with an optional series fallback indicator.
     * A fallback card is created when a recurring series has no remaining
     * upcoming occurrences, allowing the user to edit or delete the series.
     * @param eventId the original event's database ID
     * @param name the event name
     * @param date the event's original start date
     * @param time the event time
     * @param frequency the recurrence frequency
     * @param seriesFallback whether the card represents the entire series
     */
    public EventOccurrence(
            int eventId,
            String name,
            String date,
            String time,
            String frequency,
            boolean seriesFallback) {

        // Stores the event information without allowing it to be changed later.

        // Stores the original event ID for editing and deletion.
        this.eventId = eventId;

        // Stores the event name for display and searching.
        this.name = name;

        // Stores the date for display, filtering, and sorting.
        this.date = date;

        // Stores the event time for display and sorting.
        this.time = time;

        // Stores the recurrence frequency for identifying repeating events.
        this.frequency = frequency;

        // Stores whether the card represents the entire recurring series.
        this.seriesFallback = seriesFallback;
    }

    /**
     * Retrieves the original event's database ID.
     * @return the event ID
     */
    public int getEventId() {

        // Returns the ID used to access the original database record.
        return eventId;
    }

    /**
     * Retrieves the event name.
     * @return the event name
     */
    public String getName() {

        // Returns the event name for display, searching, and sorting.
        return name;
    }

    /**
     * Retrieves the occurrence date.
     * @return the occurrence date
     */
    public String getDate() {

        // Returns the stored date for display, filtering, and sorting.
        return date;
    }

    /**
     * Retrieves the event time.
     * @return the event time
     */
    public String getTime() {

        // Returns the stored time for display and sorting.
        return time;
    }

    /**
     * Retrieves the recurrence frequency.
     * @return the recurrence frequency, or null for one-time events
     */
    public String getFrequency() {

        // Returns the stored recurrence frequency.
        return frequency;
    }

    /**
     * Checks whether the card represents a recurring series
     * rather than an individual occurrence.
     * @return true if the card represents the entire series
     */
    public boolean isSeriesFallback() {

        // Returns the indicator used to identify a series fallback card.
        return seriesFallback;
    }

    /**
     * Checks whether the event has recurrence settings.
     * @return true if the event is recurring, or false otherwise
     */
    public boolean isRecurring() {

        // Returns true when a recurrence frequency is present.
        // Returns false for one-time events.
        return frequency != null;
    }
}