package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.dao.EventDAO;
import com.eventflow.model.Event;
import com.eventflow.model.EventStatus;
import com.eventflow.service.AuthService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for "My Events" – shows all events created by the logged-in Club Head.
 */
public class MyEventsController implements Initializable {

    @FXML private TextField         searchField;
    @FXML private ComboBox<String>  statusFilter;
    @FXML private VBox              eventsContainer;

    private final EventDAO   eventDAO = new EventDAO();
    private final AuthService auth    = AuthService.getInstance();
    private List<Event>      allEvents;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Status filter options
        statusFilter.getItems().addAll(
            "All", "DRAFT", "PENDING_APPROVAL", "APPROVED", "REJECTED", "CHANGES_REQUESTED");
        statusFilter.setValue("All");

        loadEvents();
    }

    private void loadEvents() {
        allEvents = eventDAO.findByCreator(auth.getCurrentUser().getId());
        renderEvents(allEvents);
    }

    @FXML private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();

        List<Event> filtered = allEvents.stream()
            .filter(e -> {
                boolean matchQuery = query.isEmpty()
                    || e.getTitle().toLowerCase().contains(query)
                    || e.getVenue().toLowerCase().contains(query);
                boolean matchStatus = status.equals("All")
                    || e.getStatus().name().equals(status);
                return matchQuery && matchStatus;
            }).toList();
        renderEvents(filtered);
    }

    @FXML private void clearFilter() {
        searchField.clear();
        statusFilter.setValue("All");
        renderEvents(allEvents);
    }

    @FXML private void createNew() { App.navigateTo("EventCreation"); }
    @FXML private void goBack()    { App.navigateTo("Dashboard"); }

    private void renderEvents(List<Event> events) {
        eventsContainer.getChildren().clear();

        if (events.isEmpty()) {
            Label msg = new Label("No events found. Click \"New Event\" to create one.");
            msg.setStyle("-fx-text-fill: #475569; -fx-font-size: 14px; -fx-padding: 32px;");
            eventsContainer.getChildren().add(msg);
            return;
        }

        for (Event e : events) {
            VBox card = buildEventCard(e);
            eventsContainer.getChildren().add(card);
        }
    }

    private VBox buildEventCard(Event event) {
        VBox card = new VBox(8);
        card.setStyle(
            "-fx-background-color: #1a1d27;"
            + "-fx-background-radius: 10px;"
            + "-fx-border-color: #252836;"
            + "-fx-border-radius: 10px;"
            + "-fx-border-width: 1px;"
            + "-fx-padding: 16px;"
            + "-fx-cursor: hand;");

        // Title row
        HBox titleRow = new HBox(12);
        Label title = new Label(event.getTitle());
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #e2e8f0;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusBadge = new Label(event.getStatus().getDisplayName());
        statusBadge.setStyle("-fx-background-radius: 20px; -fx-padding: 3px 12px; -fx-font-size: 11px;"
            + "-fx-font-weight: bold; -fx-text-fill: white; -fx-background-color: "
            + getStatusColor(event.getStatus()) + ";");
        titleRow.getChildren().addAll(title, spacer, statusBadge);

        // Meta row
        Label meta = new Label(
            "📅 " + event.getDate()
            + "   🕐 " + event.getStartTime() + " – " + event.getEndTime()
            + "   📍 " + event.getVenue()
            + "   💰 ₹" + event.getBudget().toPlainString());
        meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12px;");

        // Workflow progress bar
        HBox workflowRow = buildProgressBar(event);

        // Action buttons
        HBox actions = new HBox(8);
        Button viewBtn = new Button("View Details");
        viewBtn.getStyleClass().add("btn-secondary");
        viewBtn.setOnAction(a -> App.navigateToEventDetails(event));

        actions.getChildren().add(viewBtn);

        if (event.getStatus() == EventStatus.CHANGES_REQUESTED) {
            Button editBtn = new Button("✏ Edit & Resubmit");
            editBtn.getStyleClass().add("btn-primary");
            editBtn.setOnAction(a -> {
                App.setEditingEvent(event);
                App.navigateTo("EventCreation");
            });
            actions.getChildren().add(editBtn);
        }

        card.getChildren().addAll(titleRow, meta, workflowRow, actions);
        card.setOnMouseClicked(e -> App.navigateToEventDetails(event));
        return card;
    }

    private HBox buildProgressBar(Event event) {
        HBox bar = new HBox(4);
        bar.setStyle("-fx-padding: 4px 0;");

        int current = event.getCurrentStep();
        int total   = 10; // max steps

        for (int i = 1; i <= total; i++) {
            javafx.scene.shape.Rectangle seg = new javafx.scene.shape.Rectangle(0, 6);
            seg.setArcWidth(6);
            seg.setArcHeight(6);
            HBox.setHgrow(
                new Label(), javafx.scene.layout.Priority.ALWAYS); // spacer hack
            if (event.getStatus() == EventStatus.APPROVED) {
                seg.setFill(javafx.scene.paint.Color.web("#22c55e"));
            } else if (event.getStatus() == EventStatus.REJECTED) {
                seg.setFill(i <= current
                    ? javafx.scene.paint.Color.web("#ef4444")
                    : javafx.scene.paint.Color.web("#2d2f45"));
            } else {
                seg.setFill(i < current
                    ? javafx.scene.paint.Color.web("#22c55e")
                    : (i == current ? javafx.scene.paint.Color.web("#6c63ff")
                    : javafx.scene.paint.Color.web("#2d2f45")));
            }
            HBox.setHgrow(new Label(), Priority.ALWAYS);
            bar.getChildren().add(seg);
        }

        Label stepLabel = new Label(
            event.getStatus() == EventStatus.APPROVED ? "All steps completed"
            : event.getStatus() == EventStatus.REJECTED ? "Rejected"
            : "Step " + current + " / " + total);
        stepLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b; -fx-padding: 0 0 0 8px;");
        bar.getChildren().add(stepLabel);
        return bar;
    }

    private String getStatusColor(EventStatus status) {
        return switch (status) {
            case APPROVED          -> "#16a34a";
            case PENDING_APPROVAL  -> "#d97706";
            case REJECTED          -> "#dc2626";
            case CHANGES_REQUESTED -> "#2563eb";
            default                -> "#475569";
        };
    }
}
