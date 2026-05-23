package com.eventflow.service;

import com.eventflow.dao.EventDAO;
import com.eventflow.model.Event;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Service responsible for detecting venue/time conflicts between events.
 *
 * CONFLICT RULE:
 *   Two events conflict if they share the SAME venue on the SAME date
 *   AND their time intervals overlap.
 *
 * TIME OVERLAP CHECK:
 *   Intervals [s1, e1] and [s2, e2] overlap iff: s1 < e2 AND e1 > s2
 */
public class ConflictDetectionService {

    private final EventDAO eventDAO;

    public ConflictDetectionService() {
        this.eventDAO = new EventDAO();
    }

    /**
     * Returns true if the given event details conflict with any existing event.
     *
     * @param date      proposed event date
     * @param venue     proposed venue
     * @param startTime proposed start time
     * @param endTime   proposed end time
     * @param excludeId event ID to exclude (use -1 for new events)
     * @return true if conflict exists
     */
    public boolean hasConflict(LocalDate date, String venue,
                                LocalTime startTime, LocalTime endTime,
                                int excludeId) {
        if (date == null || venue == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException("Date, venue, start time, and end time are required.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        return eventDAO.hasConflict(date, venue, startTime, endTime, excludeId);
    }

    /**
     * Returns a list of conflicting events (for displaying to the user which event blocks the slot).
     */
    public List<Event> getConflicts(LocalDate date, String venue,
                                     LocalTime startTime, LocalTime endTime,
                                     int excludeId) {
        return eventDAO.getConflictingEvents(date, venue, startTime, endTime, excludeId);
    }

    /**
     * Convenience overload for new events (no ID to exclude).
     */
    public boolean hasConflict(LocalDate date, String venue,
                                LocalTime startTime, LocalTime endTime) {
        return hasConflict(date, venue, startTime, endTime, -1);
    }

    /**
     * Validates event times (basic sanity check before DB query).
     * @return null if valid, or an error message string
     */
    public String validateTimes(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (date == null) return "Event date is required.";
        if (startTime == null) return "Start time is required.";
        if (endTime == null) return "End time is required.";
        if (!endTime.isAfter(startTime)) return "End time must be after start time.";
        if (date.isBefore(LocalDate.now())) return "Event date cannot be in the past.";
        return null; // valid
    }
}
