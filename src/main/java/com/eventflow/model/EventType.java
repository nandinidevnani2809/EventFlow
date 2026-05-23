package com.eventflow.model;

/**
 * Enum representing the type of event.
 * Affects which approvers are required in the workflow.
 */
public enum EventType {
    NORMAL("Normal"),
    HOSTEL("Hostel"),
    LATE_NIGHT("Late Night");

    private final String displayName;

    EventType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
