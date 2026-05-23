package com.eventflow.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Represents an event proposal submitted by a Club Head.
 * An event moves through a multi-level approval workflow before being approved.
 */
public class Event {
    private int id;
    private String title;
    private String description;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue;
    private int expectedParticipants;
    private BigDecimal budget;
    private EventType eventType;
    private EventStatus status;
    private int createdBy;            // FK → users.id
    private int currentStep;          // Current workflow step order
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Transient fields (joined from DB, not stored directly)
    private String createdByName;

    public Event() {}

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getId()                          { return id; }
    public String getTitle()                    { return title; }
    public String getDescription()              { return description; }
    public LocalDate getDate()                  { return date; }
    public LocalTime getStartTime()             { return startTime; }
    public LocalTime getEndTime()               { return endTime; }
    public String getVenue()                    { return venue; }
    public int getExpectedParticipants()        { return expectedParticipants; }
    public BigDecimal getBudget()               { return budget; }
    public EventType getEventType()             { return eventType; }
    public EventStatus getStatus()              { return status; }
    public int getCreatedBy()                   { return createdBy; }
    public int getCurrentStep()                 { return currentStep; }
    public LocalDateTime getCreatedAt()         { return createdAt; }
    public LocalDateTime getUpdatedAt()         { return updatedAt; }
    public String getCreatedByName()            { return createdByName; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(int id)                                       { this.id = id; }
    public void setTitle(String title)                              { this.title = title; }
    public void setDescription(String description)                  { this.description = description; }
    public void setDate(LocalDate date)                             { this.date = date; }
    public void setStartTime(LocalTime startTime)                   { this.startTime = startTime; }
    public void setEndTime(LocalTime endTime)                       { this.endTime = endTime; }
    public void setVenue(String venue)                              { this.venue = venue; }
    public void setExpectedParticipants(int expectedParticipants)   { this.expectedParticipants = expectedParticipants; }
    public void setBudget(BigDecimal budget)                        { this.budget = budget; }
    public void setEventType(EventType eventType)                   { this.eventType = eventType; }
    public void setStatus(EventStatus status)                       { this.status = status; }
    public void setCreatedBy(int createdBy)                         { this.createdBy = createdBy; }
    public void setCurrentStep(int currentStep)                     { this.currentStep = currentStep; }
    public void setCreatedAt(LocalDateTime createdAt)               { this.createdAt = createdAt; }
    public void setUpdatedAt(LocalDateTime updatedAt)               { this.updatedAt = updatedAt; }
    public void setCreatedByName(String name)                       { this.createdByName = name; }

    // ── Business logic helpers ────────────────────────────────────────────────

    /** Returns true if the event qualifies as late-night (ends after 20:00) */
    public boolean isLateNight() {
        return eventType == EventType.LATE_NIGHT
               || (endTime != null && endTime.isAfter(LocalTime.of(20, 0)));
    }

    /** Returns true if the event is a hostel event */
    public boolean isHostel() {
        return eventType == EventType.HOSTEL;
    }

    /** Returns true if the event requires Rector approval */
    public boolean requiresRector() {
        return isLateNight() || isHostel();
    }

    /** Returns true if the event has a non-zero budget */
    public boolean hasBudget() {
        return budget != null && budget.compareTo(BigDecimal.ZERO) > 0;
    }

    @Override
    public String toString() {
        return title + " on " + date + " at " + venue;
    }
}
