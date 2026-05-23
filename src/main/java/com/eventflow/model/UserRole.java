package com.eventflow.model;

/**
 * Enum representing all user roles in the system.
 * Each role maps to a specific level in the approval workflow.
 */
public enum UserRole {
    CLUB_HEAD("Club Head"),
    STUDENT_COUNCIL("Student Council"),
    TREASURER("Treasurer"),
    FACULTY_MENTOR("Faculty Mentor"),
    PROGRAM_CHAIR("Program Chair / Dean"),
    ADMIN_OFFICE("Admin Office"),
    ACCOUNTS("Accounts Department"),
    RECTOR("Rector"),
    SECURITY_OFFICER("Security Officer"),
    DEPUTY_REGISTRAR("Deputy Registrar"),
    DIRECTOR("Director");

    private final String displayName;

    UserRole(String displayName) {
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
