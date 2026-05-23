package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.service.AuthService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the Login screen.
 * Validates credentials against the database via AuthService (BCrypt).
 */
public class LoginController {

    @FXML private TextField      emailField;
    @FXML private PasswordField  passwordField;
    @FXML private Button         loginButton;
    @FXML private Label          errorLabel;

    private final AuthService authService = AuthService.getInstance();

    /**
     * Called when the "Sign In" button is clicked.
     * Validates input, calls AuthService, and navigates to Dashboard.
     */
    @FXML
    private void handleLogin(ActionEvent event) {
        String email    = emailField.getText().trim();
        String password = passwordField.getText();

        // ── Input validation ─────────────────────────────────────────
        if (email.isEmpty() || password.isEmpty()) {
            showError("Please enter your email and password.");
            return;
        }

        // ── Disable button while processing ──────────────────────────
        loginButton.setDisable(true);
        loginButton.setText("Signing in...");
        clearError();

        // ── Attempt login ────────────────────────────────────────────────────────
        try {
            boolean success = authService.login(email, password);
            if (success) {
                App.navigateTo("Dashboard");
            } else {
                showError("Invalid email or password. Please try again.");
            }
        } catch (RuntimeException e) {
            String msg = e.getMessage();
            if (msg != null && msg.contains("Cannot connect")) {
                showError("⚠ Database Error:\n"
                    + "Cannot connect to MySQL.\n"
                    + "• Ensure MySQL Server is running\n"
                    + "• Update db.password in db.properties\n"
                    + "• Port: 330");
            } else {
                showError("Connection error: " + msg);
            }
        } finally {
            loginButton.setDisable(false);
            loginButton.setText("Sign In →");
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void showError(String msg) {
        errorLabel.setText(msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
