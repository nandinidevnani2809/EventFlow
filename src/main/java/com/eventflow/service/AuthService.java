package com.eventflow.service;

import com.eventflow.dao.UserDAO;
import com.eventflow.model.User;
import at.favre.lib.crypto.bcrypt.BCrypt;

/**
 * Authentication service managing user login and the currently logged-in session.
 * Uses BCrypt for secure password verification.
 */
public class AuthService {

    private static AuthService instance;
    private User currentUser;
    private final UserDAO userDAO;

    private AuthService() {
        this.userDAO = new UserDAO();
    }

    public static synchronized AuthService getInstance() {
        if (instance == null) {
            instance = new AuthService();
        }
        return instance;
    }

    /**
     * Attempts to log in with the given credentials.
     *
     * @param email    user email
     * @param password plaintext password entered by the user
     * @return true if login succeeded, false otherwise
     */
    public boolean login(String email, String password) {
        User user = userDAO.findByEmail(email);
        if (user == null) {
            return false; // No user found
        }
        // Verify BCrypt hash
        BCrypt.Result result = BCrypt.verifyer().verify(password.toCharArray(), user.getPassword());
        if (result.verified) {
            currentUser = user;
            System.out.println("[Auth] Logged in as: " + user.getName() + " (" + user.getRole() + ")");
            return true;
        }
        return false;
    }

    /**
     * Returns the currently logged-in user.
     * Call after a successful login.
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Logs out the current user.
     */
    public void logout() {
        System.out.println("[Auth] Logged out: " + (currentUser != null ? currentUser.getName() : "none"));
        currentUser = null;
    }

    /**
     * Returns true if a user is currently logged in.
     */
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Utility: hashes a plaintext password using BCrypt.
     * Use this when creating seed data or new users.
     */
    public static String hashPassword(String plaintext) {
        return BCrypt.withDefaults().hashToString(10, plaintext.toCharArray());
    }
}
