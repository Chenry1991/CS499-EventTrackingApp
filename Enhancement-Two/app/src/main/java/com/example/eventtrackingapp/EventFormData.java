package com.example.eventtrackingapp;

/**
 * Stores event details and recurrence settings entered by the user.
 * Groups event information into a single object so AddEditEventActivity
 * can pass the data between methods without using individual parameters.
 */
public class EventFormData {

    // Basic event information entered by the user.

    // Stores the name of the event.
    private String name;

    // Stores the event's start date.
    private String startDate;

    // Stores the scheduled time of the event.
    private String time;

    // Stores additional information about the event.
    private String details;

    // Recurrence settings for repeating events.

    // Stores how often the event repeats.
    // A null value represents a one-time event.
    private String frequency;

    // Stores the optional date when the recurring series ends.
    private String endDate;

    /**
     * Creates an EventFormData object with the event information
     * and recurrence settings provided by the user.
     * @param name the event name
     * @param startDate the event start date
     * @param time the event time
     * @param details the event description
     * @param frequency the recurrence frequency, or null if not recurring
     * @param endDate the optional recurrence end date
     */
    public EventFormData(
            String name,
            String startDate,
            String time,
            String details,
            String frequency,
            String endDate) {

        // Stores the event name provided by the user.
        this.name = name;

        // Stores the event start date provided by the user.
        this.startDate = startDate;

        // Stores the selected event time.
        this.time = time;

        // Stores the additional event details.
        this.details = details;

        // Stores the selected recurrence frequency.
        this.frequency = frequency;

        // Stores the optional recurrence end date.
        this.endDate = endDate;
    }

    /**
     * Returns the event name.
     * @return the event name
     */
    public String getName() {

        // Returns the stored event name for validation and saving.
        return name;
    }

    /**
     * Returns the event start date.
     * @return the event start date
     */
    public String getStartDate() {

        // Returns the stored start date for validation and saving.
        return startDate;
    }

    /**
     * Returns the event time.
     * @return the event time
     */
    public String getTime() {

        // Returns the stored event time.
        return time;
    }

    /**
     * Returns the event description.
     * @return the event description
     */
    public String getDetails() {

        // Returns the additional information entered for the event.
        return details;
    }

    /**
     * Returns the recurrence frequency for the event.
     * @return the recurrence frequency, or null if not recurring
     */
    public String getFrequency() {

        // Returns the stored repeat frequency.
        return frequency;
    }

    /**
     * Returns the recurrence end date for the event.
     * @return the recurrence end date, or null if no end date was provided
     */
    public String getEndDate() {

        // Returns the stored recurrence end date.
        return endDate;
    }

    /**
     * Updates the event start date using a previously validated value.
     * @param startDate the validated event start date
     */
    public void setStartDate(String startDate) {

        // Replaces the original start date with the validated date.
        this.startDate = startDate;
    }

    /**
     * Updates the recurrence end date using a previously validated value.
     * @param endDate the validated recurrence end date
     */
    public void setEndDate(String endDate) {

        // Replaces the original end date with the validated date.
        this.endDate = endDate;
    }
}