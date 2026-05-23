package com.eventflow.service;

import com.eventflow.dao.NotificationDAO;
import com.eventflow.dao.UserDAO;
import com.eventflow.model.Notification;
import com.eventflow.model.User;
import com.eventflow.model.UserRole;

import java.util.List;

/**
 * Service for creating and dispatching notifications to users.
 * Notifications are stored in the database and shown in the UI bell icon.
 */
public class NotificationService {

    private final NotificationDAO notificationDAO;
    private final UserDAO userDAO;

    public NotificationService() {
        this.notificationDAO = new NotificationDAO();
        this.userDAO = new UserDAO();
    }

    /**
     * Sends a notification to a specific user by their ID.
     */
    public void notifyUser(int userId, String message) {
        Notification notification = new Notification(userId, message);
        notificationDAO.save(notification);
        System.out.println("[Notify] → User #" + userId + ": " + message);
    }

    /**
     * Sends a notification to all users with a given role name.
     * Used to notify the next approver in the workflow chain.
     *
     * @param roleName  the role name (e.g., "STUDENT_COUNCIL")
     * @param message   the notification message
     */
    public void notifyRole(String roleName, String message) {
        try {
            UserRole role = UserRole.valueOf(roleName);
            List<User> users = userDAO.findByRole(role);
            for (User user : users) {
                notifyUser(user.getId(), message);
            }
        } catch (IllegalArgumentException e) {
            System.err.println("[Notify] Unknown role: " + roleName);
        }
    }

    /**
     * Notifies the club head (event creator) about a specific outcome.
     *
     * @param creatorId   user ID of the Club Head who created the event
     * @param eventTitle  title of the event
     * @param outcome     "APPROVED", "REJECTED", or "CHANGES_REQUESTED"
     * @param byRoleName  the role that made the decision
     * @param comments    optional approver comments
     */
    public void notifyClubHead(int creatorId, String eventTitle,
                                String outcome, String byRoleName, String comments) {
        String message = switch (outcome) {
            case "APPROVED"          -> "🎉 Your event \"" + eventTitle + "\" was APPROVED by " + byRoleName + ".";
            case "REJECTED"          -> "❌ Your event \"" + eventTitle + "\" was REJECTED by " + byRoleName
                                        + (comments != null ? ". Reason: " + comments : ".");
            case "CHANGES_REQUESTED" -> "🔄 Changes requested for \"" + eventTitle + "\" by " + byRoleName
                                        + (comments != null ? ": " + comments : ".");
            default                  -> "Update for event \"" + eventTitle + "\": " + outcome;
        };
        notifyUser(creatorId, message);
    }
}
