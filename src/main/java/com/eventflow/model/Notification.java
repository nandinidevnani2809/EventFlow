package com.eventflow.model;

import java.time.LocalDateTime;

/**
 * Represents a notification sent to a user about workflow events.
 * Notifications are created when approvals happen or changes are requested.
 */
public class Notification {
    private int id;
    private int userId;
    private String message;
    private boolean isRead;
    private LocalDateTime createdAt;

    public Notification() {}

    public Notification(int userId, String message) {
        this.userId = userId;
        this.message = message;
        this.isRead = false;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getId()                  { return id; }
    public int getUserId()              { return userId; }
    public String getMessage()          { return message; }
    public boolean isRead()             { return isRead; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(int id)                       { this.id = id; }
    public void setUserId(int userId)               { this.userId = userId; }
    public void setMessage(String message)          { this.message = message; }
    public void setRead(boolean read)               { isRead = read; }
    public void setCreatedAt(LocalDateTime at)      { this.createdAt = at; }

    @Override
    public String toString() {
        return "[" + (isRead ? "READ" : "UNREAD") + "] " + message;
    }
}
