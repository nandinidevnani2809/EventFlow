package com.eventflow.model;

import java.time.LocalDateTime;

/**
 * Represents an approval action taken by an approver on an event.
 * Each record captures who approved/rejected, what their comments were, and when.
 */
public class Approval {
    private int id;
    private int eventId;
    private int approverId;
    private String role;
    private ApprovalStatus status;
    private String comments;
    private LocalDateTime timestamp;

    // Transient joined fields
    private String approverName;
    private String eventTitle;

    public Approval() {}

    public Approval(int eventId, int approverId, String role, ApprovalStatus status, String comments) {
        this.eventId = eventId;
        this.approverId = approverId;
        this.role = role;
        this.status = status;
        this.comments = comments;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getId()                  { return id; }
    public int getEventId()             { return eventId; }
    public int getApproverId()          { return approverId; }
    public String getRole()             { return role; }
    public ApprovalStatus getStatus()   { return status; }
    public String getComments()         { return comments; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getApproverName()     { return approverName; }
    public String getEventTitle()       { return eventTitle; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(int id)                           { this.id = id; }
    public void setEventId(int eventId)                 { this.eventId = eventId; }
    public void setApproverId(int approverId)           { this.approverId = approverId; }
    public void setRole(String role)                    { this.role = role; }
    public void setStatus(ApprovalStatus status)        { this.status = status; }
    public void setComments(String comments)            { this.comments = comments; }
    public void setTimestamp(LocalDateTime timestamp)   { this.timestamp = timestamp; }
    public void setApproverName(String name)            { this.approverName = name; }
    public void setEventTitle(String title)             { this.eventTitle = title; }

    @Override
    public String toString() {
        return role + " → " + status.getDisplayName()
               + (comments != null ? ": " + comments : "");
    }
}
