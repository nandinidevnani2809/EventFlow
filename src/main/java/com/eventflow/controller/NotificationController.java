package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.dao.NotificationDAO;
import com.eventflow.model.Notification;
import com.eventflow.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for the Notifications screen.
 * Shows all notifications for the current user with read/unread indicators.
 */
public class NotificationController implements Initializable {

    @FXML private VBox notifContainer;

    private final NotificationDAO notifDAO = new NotificationDAO();
    private final AuthService auth         = AuthService.getInstance();
    private List<Notification> notifications;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadNotifications();
    }

    private void loadNotifications() {
        int userId = auth.getCurrentUser().getId();
        notifications = notifDAO.findByUser(userId);
        renderNotifications();
    }

    private void renderNotifications() {
        notifContainer.getChildren().clear();

        if (notifications.isEmpty()) {
            Label msg = new Label("🔔 No notifications yet.");
            msg.setStyle("-fx-text-fill: #475569; -fx-font-size: 14px; -fx-padding: 32px;");
            notifContainer.getChildren().add(msg);
            return;
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d, yyyy  HH:mm");

        for (Notification n : notifications) {
            HBox card = new HBox(12);
            card.setPadding(new Insets(14, 16, 14, 16));
            card.setStyle(
                "-fx-background-color: " + (n.isRead() ? "#1a1d27" : "#2d1b69") + ";"
                + "-fx-background-radius: 10px;"
                + "-fx-border-color: " + (n.isRead() ? "#252836" : "#6c63ff66") + ";"
                + "-fx-border-radius: 10px;"
                + "-fx-border-width: 1px;"
                + "-fx-cursor: hand;");

            // Unread indicator dot
            Label dot = new Label("●");
            dot.setStyle("-fx-text-fill: " + (n.isRead() ? "#252836" : "#a78bfa") + "; -fx-font-size: 10px;");

            VBox content = new VBox(4);
            HBox.setHgrow(content, Priority.ALWAYS);

            Label msg = new Label(n.getMessage());
            msg.setStyle("-fx-text-fill: " + (n.isRead() ? "#94a3b8" : "#e2e8f0") + "; -fx-font-size: 13px;");
            msg.setWrapText(true);

            Label time = new Label(n.getCreatedAt() != null ? n.getCreatedAt().format(fmt) : "");
            time.setStyle("-fx-text-fill: #475569; -fx-font-size: 11px;");

            content.getChildren().addAll(msg, time);
            card.getChildren().addAll(dot, content);

            // Click to mark as read
            final int nId = n.getId();
            card.setOnMouseClicked(e -> {
                if (!n.isRead()) {
                    notifDAO.markAsRead(nId);
                    n.setRead(true);
                    renderNotifications(); // re-render
                }
            });

            notifContainer.getChildren().add(card);
        }
    }

    @FXML
    private void markAllRead() {
        notifDAO.markAllAsRead(auth.getCurrentUser().getId());
        loadNotifications();
    }

    @FXML
    private void goBack() { App.navigateTo("Dashboard"); }
}
