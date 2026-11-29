package com.example.eventtrackingapp;

/**
 * Stores event details and recurrence settings entered by the user.
 * Groups event information into a single object so AddEditEventActivity
 * can pass the data between methods without using individual parameters.
 */
public class EventFormData {

    // Basic event information entered by the user.
    private String name;
    private String startDate;
    private String time;
    private String details;

    // Recurrence settings for repeating events.
    private String frequency;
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

        this.name = name;
        this.startDate = startDate;
        this.time = time;
        this.details = details;
        this.frequency = frequency;
        this.endDate = endDate;
    }

    /**
     * Returns the event name.
     * @return the event name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the event start date.
     * @return the event start date
     */
    public String getStartDate() {
        return startDate;
    }

    /**
     * Returns the event time.
     * @return the event time
     */
    public String getTime() {
        return time;
    }

    /**
     * Returns the event description.
     * @return the event description
     */
    public String getDetails() {
        return details;
    }

    /**
     * Returns the recurrence frequency for the event.
     * @return the recurrence frequency, or null if not recurring
     */
    public String getFrequency() {
        return frequency;
    }

    /**
     * Returns the recurrence end date for the event.
     * @return the recurrence end date, or null if no end date was provided
     */
    public String getEndDate() {
        return endDate;
    }

    /**
     * Updates the event start date using a previously validated value.
     * @param startDate the validated event start date
     */
    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    /**
     * Updates the recurrence end date using a previously validated value.
     * @param endDate the validated recurrence end date
     */
    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}