package com.example.eventtrackingapp;

// Imports ArrayList to create lists of matching and sorted occurrences.
import java.util.ArrayList;

// Imports List to work with collections of event occurrences.
import java.util.List;

// Imports HashMap to index occurrences by event name.
import java.util.HashMap;

// Imports Locale to maintain consistent case conversions.
import java.util.Locale;

// Imports Comparator to define how occurrences are sorted.
import java.util.Comparator;

// Imports Date to compare event dates.
import java.util.Date;

/**
 * Provides search, filtering, and sorting functionality
 * for saved events and generated recurring occurrences.
 */
public class EventSearchService {

    /**
     * Searches event occurrences for names containing the search text.
     * Uses a linear search to examine each occurrence individually.
     * The search is not case-sensitive.
     *
     * @param occurrences the events and occurrences to search
     * @param searchText the text entered by the user
     * @return a list of occurrences matching the search text
     */
    public List<EventOccurrence> searchByName(
            List<EventOccurrence> occurrences,
            String searchText) {

        // Creates a list to store matching occurrences.
        // Keeps the original list of occurrences unchanged.
        List<EventOccurrence> results = new ArrayList<>();

        // Returns all occurrences when no search text is provided.
        if (searchText == null || searchText.trim().isEmpty()) {

            // Copies all occurrences into the results list.
            results.addAll(occurrences);

            // Returns the complete list without applying a search.
            return results;
        }

        // Prepares the search text for case-insensitive comparisons.
        // Removes leading and trailing whitespace from the search text.
        String searchTerm = searchText.trim();

        // Examines each occurrence for a matching event name.
        // Uses a linear search because partial names may match multiple events.
        for (EventOccurrence occurrence : occurrences) {

            // Checks that the occurrence has an event name.
            // Converts both the event name and search text to lowercase.
            // Uses contains() to support partial-name searches.
            if (occurrence.getName() != null &&
                    occurrence.getName().toLowerCase(
                            java.util.Locale.ROOT
                    ).contains(searchTerm.toLowerCase(
                            java.util.Locale.ROOT
                    ))) {

                // Adds the matching occurrence to the results list.
                results.add(occurrence);
            }
        }

        // Returns all occurrences containing the search text.
        return results;
    }

    /**
     * Builds a HashMap index of event occurrences using their names.
     * Groups occurrences with the same name together.
     * Event names are stored in lowercase for case-insensitive lookups.
     *
     * @param occurrences the events and occurrences to index
     * @return a HashMap containing event names and their occurrences
     */
    public HashMap<String, List<EventOccurrence>> buildNameIndex(
            List<EventOccurrence> occurrences) {

        // Creates a HashMap to organize occurrences by event name.
        // Uses the normalized event name as the key.
        // Uses a list of matching occurrences as the value.
        HashMap<String, List<EventOccurrence>> nameIndex =
                new HashMap<>();

        // Examines each occurrence and retrieves its event name.
        for (EventOccurrence occurrence : occurrences) {

            // Checks whether the occurrence is missing an event name.
            if (occurrence.getName() == null) {

                // Skips the occurrence because it cannot be indexed by name.
                continue;
            }

            // Normalizes the name for case-insensitive lookups.
            // Removes extra whitespace and converts the name to lowercase.
            String eventName =
                    occurrence.getName().trim().toLowerCase(Locale.ROOT);

            // Creates a list for the name if one does not already exist.
            if (!nameIndex.containsKey(eventName)) {

                // Adds the event name as a new key in the HashMap.
                // Creates an empty list to hold occurrences with that name.
                nameIndex.put(eventName, new ArrayList<>());
            }

            // Adds the occurrence to the corresponding name.
            // Retrieves the list associated with the normalized event name.
            List<EventOccurrence> matchingEvents = nameIndex.get(eventName);

            // Checks that the list was successfully retrieved.
            if (matchingEvents != null) {

                // Adds the occurrence to the list associated with its name.
                // Allows multiple occurrences to share the same HashMap key.
                matchingEvents.add(occurrence);
            }
        }

        // Returns the completed index for exact-name lookups.
        return nameIndex;
    }

    /**
     * Finds event occurrences matching an exact event name.
     * Uses a HashMap index for efficient name lookups.
     * The lookup is not case-sensitive.
     *
     * @param nameIndex the HashMap containing indexed event occurrences
     * @param eventName the exact event name to find
     * @return a list of occurrences matching the event name
     */
    public List<EventOccurrence> findByExactName(
            HashMap<String, List<EventOccurrence>> nameIndex,
            String eventName) {

        // Returns an empty list when no event name is provided.
        if (eventName == null || eventName.trim().isEmpty()) {

            // Returns an empty list because an exact name is required.
            return new ArrayList<>();
        }

        // Normalizes the event name to match the HashMap keys.
        // Uses the same formatting applied when building the index.
        String searchName =
                eventName.trim().toLowerCase(Locale.ROOT);

        // Retrieves occurrences associated with the exact event name.
        // Uses the HashMap key instead of examining every occurrence.
        // HashMap lookups have an average time complexity of O(1).
        List<EventOccurrence> matches = nameIndex.get(searchName);

        // Returns an empty list if the event name does not exist.
        if (matches == null) {

            // Returns an empty list instead of a null value.
            return new ArrayList<>();
        }

        // Returns a copy of the matching occurrences.
        // Prevents changes to the returned list from affecting the index.
        return new ArrayList<>(matches);
    }

    /**
     * Sorts event occurrences by date and time in ascending order.
     * Uses a Comparator to compare occurrences chronologically.
     *
     * @param occurrences the event occurrences to sort
     * @return a new list sorted by date and time, earliest first
     */
    public List<EventOccurrence> sortByDateAscending(
            List<EventOccurrence> occurrences) {

        // Creates a copy to avoid modifying the original list.
        List<EventOccurrence> sortedEvents =
                new ArrayList<>(occurrences);

        // Compares event dates first, followed by event times.
        Comparator<EventOccurrence> dateComparator =

                // Uses the stored date as the primary sorting value.
                // Dates in yyyy-MM-dd format can be sorted as strings.
                Comparator.comparing(EventOccurrence::getDate)

                        // Compares event times when two dates are the same.
                        .thenComparingInt(

                                // Converts the event time into a numeric value.
                                occurrence -> EventValidator.parseTime(

                                        // Retrieves the time associated with the occurrence.
                                        occurrence.getTime()
                                )
                        );

        // Sorts the copied list using the date and time comparator.
        sortedEvents.sort(dateComparator);

        // Returns the sorted occurrences from earliest to latest.
        return sortedEvents;
    }

    /**
     * Sorts event occurrences by date and time in descending order.
     * Reverses the ascending Comparator results.
     *
     * @param occurrences the event occurrences to sort
     * @return a new list sorted by date and time, latest first
     */
    public List<EventOccurrence> sortByDateDescending(
            List<EventOccurrence> occurrences) {

        // Sorts occurrences in ascending order first.
        // Reuses the existing method instead of defining another comparator.
        List<EventOccurrence> sortedEvents =
                sortByDateAscending(occurrences);

        // Reverses the list to display the latest events first.
        // Changes the order of the copied list without affecting the original.
        java.util.Collections.reverse(sortedEvents);

        // Returns the sorted occurrences from latest to earliest.
        return sortedEvents;
    }

    /**
     * Sorts event occurrences alphabetically by event name.
     * Uses a Comparator to perform case-insensitive comparisons.
     *
     * @param occurrences the event occurrences to sort
     * @return a new list sorted alphabetically by event name
     */
    public List<EventOccurrence> sortByNameAscending(
            List<EventOccurrence> occurrences) {

        // Creates a copy to avoid modifying the original list.
        List<EventOccurrence> sortedEvents =
                new ArrayList<>(occurrences);

        // Compares event names alphabetically, ignoring capitalization.
        Comparator<EventOccurrence> nameComparator =
                Comparator.comparing(

                        // Retrieves the event name to use for sorting.
                        EventOccurrence::getName,

                        // Places occurrences with null names before other names.
                        // Prevents null names from causing comparison errors.
                        Comparator.nullsFirst(

                                // Compares names without considering capitalization.
                                String.CASE_INSENSITIVE_ORDER
                        )
                );

        // Sorts the copied list using the event name comparator.
        sortedEvents.sort(nameComparator);

        // Returns the occurrences sorted alphabetically from A to Z.
        return sortedEvents;
    }

    /**
     * Sorts event occurrences alphabetically by event name
     * in descending order (Z–A).
     *
     * @param occurrences the event occurrences to sort
     * @return a new list sorted by event name, Z–A
     */
    public List<EventOccurrence> sortByNameDescending(
            List<EventOccurrence> occurrences) {

        // Sorts occurrences alphabetically in ascending order.
        // Reuses the existing alphabetical sorting method.
        List<EventOccurrence> sortedEvents =
                sortByNameAscending(occurrences);

        // Reverses the list to display names from Z to A.
        java.util.Collections.reverse(sortedEvents);

        // Returns the occurrences in reverse alphabetical order.
        return sortedEvents;
    }

    /**
     * Filters event occurrences to include only upcoming events.
     * Includes events scheduled for today or a future date.
     *
     * @param occurrences the event occurrences to filter
     * @return a list containing upcoming event occurrences
     */
    public List<EventOccurrence> filterUpcoming(
            List<EventOccurrence> occurrences) {

        // Creates a list to store upcoming occurrences.
        List<EventOccurrence> results = new ArrayList<>();

        // Retrieves the current date without the time component.
        java.util.Calendar calendar = java.util.Calendar.getInstance();

        // Resets the hour to midnight.
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);

        // Resets the minute to zero.
        calendar.set(java.util.Calendar.MINUTE, 0);

        // Resets the second to zero.
        calendar.set(java.util.Calendar.SECOND, 0);

        // Resets the millisecond to zero.
        calendar.set(java.util.Calendar.MILLISECOND, 0);

        // Stores today's date at midnight for date comparisons.
        Date today = calendar.getTime();

        // Examines each occurrence to determine whether it is upcoming.
        for (EventOccurrence occurrence : occurrences) {

            // Converts the stored occurrence date into a Date object.
            Date eventDate =
                    RecurrenceCalculator.tryParseDate(occurrence.getDate());

            // Includes events occurring today or in the future.
            // Excludes occurrences with invalid dates.
            if (eventDate != null && !eventDate.before(today)) {

                // Adds the upcoming occurrence to the results list.
                results.add(occurrence);
            }
        }

        // Returns the filtered list of upcoming occurrences.
        return results;
    }

    /**
     * Filters event occurrences to include only one-time events.
     * Recurring events are excluded based on their recurrence frequency.
     *
     * @param occurrences the list of event occurrences to filter
     * @return a list containing only one-time events
     */
    public List<EventOccurrence> filterOneTime(
            List<EventOccurrence> occurrences) {

        // Creates a list to store one-time events.
        List<EventOccurrence> results = new ArrayList<>();

        // Checks each occurrence for recurrence information.
        for (EventOccurrence occurrence : occurrences) {

            // One-time events do not have a recurrence frequency.
            if (occurrence.getFrequency() == null) {

                // Adds the occurrence because it does not repeat.
                results.add(occurrence);
            }
        }

        // Returns the filtered list containing only one-time events.
        return results;
    }

    /**
     * Filters event occurrences to include only recurring events.
     * One-time events are excluded based on their recurrence frequency.
     *
     * @param occurrences the list of event occurrences to filter
     * @return a list containing only recurring events
     */
    public List<EventOccurrence> filterRecurring(
            List<EventOccurrence> occurrences) {

        // Creates a list to store recurring event occurrences.
        List<EventOccurrence> results = new ArrayList<>();

        // Checks each occurrence for recurrence information.
        for (EventOccurrence occurrence : occurrences) {

            // Recurring events have an associated recurrence frequency.
            if (occurrence.getFrequency() != null) {

                // Adds the occurrence because it belongs to a recurring event.
                results.add(occurrence);
            }
        }

        // Returns the filtered list containing only recurring events.
        return results;
    }

    /**
     * Filters event occurrences to include only past events.
     * Excludes events scheduled for today or a future date.
     *
     * @param occurrences the event occurrences to filter
     * @return a list containing past event occurrences
     */
    public List<EventOccurrence> filterPast(
            List<EventOccurrence> occurrences) {

        // Creates a list to store past occurrences.
        List<EventOccurrence> results = new ArrayList<>();

        // Retrieves the current date without the time component.
        java.util.Calendar calendar = java.util.Calendar.getInstance();

        // Resets the hour to midnight.
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);

        // Resets the minute to zero.
        calendar.set(java.util.Calendar.MINUTE, 0);

        // Resets the second to zero.
        calendar.set(java.util.Calendar.SECOND, 0);

        // Resets the millisecond to zero.
        calendar.set(java.util.Calendar.MILLISECOND, 0);

        // Stores today's date at midnight for date comparisons.
        Date today = calendar.getTime();

        // Examines each occurrence to determine whether it is in the past.
        for (EventOccurrence occurrence : occurrences) {

            // Converts the stored occurrence date into a Date object.
            Date eventDate =
                    RecurrenceCalculator.tryParseDate(occurrence.getDate());

            // Includes only events occurring before today.
            // Excludes occurrences with invalid dates.
            if (eventDate != null && eventDate.before(today)) {

                // Adds the past occurrence to the results list.
                results.add(occurrence);
            }
        }

        // Returns the filtered list containing only past occurrences.
        return results;
    }

    /**
     * Filters event occurrences within a specified date range.
     * Includes events occurring on the start and end dates.
     *
     * @param occurrences the event occurrences to filter
     * @param startDate the beginning of the date range
     * @param endDate the end of the date range
     * @return a list containing occurrences within the date range
     */
    public List<EventOccurrence> filterByDateRange(
            List<EventOccurrence> occurrences,
            Date startDate,
            Date endDate) {

        // Creates a list to store occurrences within the date range.
        List<EventOccurrence> results = new ArrayList<>();

        // Returns an empty list if the date range is invalid.
        // Checks that both dates are provided and are in the correct order.
        if (startDate == null || endDate == null ||
                startDate.after(endDate)) {

            // Stops filtering because the date range is invalid.
            return results;
        }

        // Examines each occurrence to determine whether it is in range.
        for (EventOccurrence occurrence : occurrences) {

            // Converts the stored occurrence date into a Date object.
            Date eventDate =
                    RecurrenceCalculator.tryParseDate(occurrence.getDate());

            // Includes occurrences between the start and end dates.
            // Checks that the occurrence has a valid date.
            if (eventDate != null &&

                    // Includes occurrences on or after the start date.
                    !eventDate.before(startDate) &&

                    // Includes occurrences on or before the end date.
                    !eventDate.after(endDate)) {

                // Adds the occurrence because it falls within the date range.
                results.add(occurrence);
            }
        }

        // Returns the occurrences within the specified date range.
        return results;
    }

    /**
     * Filters event occurrences by recurrence frequency.
     * Supports non-recurring, daily, weekly, and monthly events.
     * The comparison is not case-sensitive.
     *
     * @param occurrences the event occurrences to filter
     * @param frequency the recurrence frequency to match
     * @return a list containing occurrences with the selected frequency
     */
    public List<EventOccurrence> filterByFrequency(
            List<EventOccurrence> occurrences,
            String frequency) {

        // Creates a list to store occurrences matching the selected frequency.
        List<EventOccurrence> results = new ArrayList<>();

        // Returns all occurrences when no frequency is selected.
        if (frequency == null || frequency.trim().isEmpty()) {

            // Copies all occurrences into the results list.
            results.addAll(occurrences);

            // Returns the complete list without filtering by frequency.
            return results;
        }

        // Normalizes the selected frequency.
        // Removes extra whitespace and converts the frequency to uppercase.
        String selectedFrequency =
                frequency.trim().toUpperCase(Locale.ROOT);

        // Examines each occurrence for a matching frequency.
        for (EventOccurrence occurrence : occurrences) {

            // Retrieves the recurrence frequency associated with the occurrence.
            String eventFrequency = occurrence.getFrequency();

            // Checks that the occurrence has a recurrence frequency.
            // Normalizes the stored frequency before comparing the values.
            if (eventFrequency != null &&
                    eventFrequency.trim().toUpperCase(Locale.ROOT)
                            .equals(selectedFrequency)) {

                // Adds the occurrence because its frequency matches the selection.
                results.add(occurrence);
            }
        }

        // Returns the occurrences matching the selected recurrence frequency.
        return results;
    }
}