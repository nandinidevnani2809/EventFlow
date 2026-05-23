package com.eventflow.model;

/**
 * Represents a user in the system.
 * Each user has a specific role that determines their access and capabilities.
 */
public class User {
    private int id;
    private String name;
    private String email;
    private String password;  // BCrypt hash
    private UserRole role;

    public User() {}

    public User(int id, String name, String email, String password, UserRole role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getId()           { return id; }
    public String getName()      { return name; }
    public String getEmail()     { return email; }
    public String getPassword()  { return password; }
    public UserRole getRole()    { return role; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(int id)               { this.id = id; }
    public void setName(String name)        { this.name = name; }
    public void setEmail(String email)      { this.email = email; }
    public void setPassword(String password){ this.password = password; }
    public void setRole(UserRole role)      { this.role = role; }

    /** Convenience: whether this user is an approver (not a club head) */
    public boolean isApprover() {
        return role != UserRole.CLUB_HEAD;
    }

    @Override
    public String toString() {
        return name + " [" + role.getDisplayName() + "]";
    }
}
