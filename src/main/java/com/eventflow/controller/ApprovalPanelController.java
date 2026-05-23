package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.dao.ApprovalDAO;
import com.eventflow.dao.EventDAO;
import com.eventflow.model.*;
import com.eventflow.service.AuthService;
import com.eventflow.service.WorkflowEngine;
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
 * Controller for the Approval Panel – used by all approver roles.
 *
 * Shows a split-view:
 *  - LEFT:  list of events pending this user's role's approval
 *  - RIGHT: selected event details + approve/reject/request-changes actions
 *
 * The workflow engine is called upon each decision.
 */
public class ApprovalPanelController implements Initializable {

    // ── FXML ──────────────────────────────────────────────────────────────────
    @FXML private Label               roleLabel;
    @FXML private Label               pendingCountLabel;
    @FXML private TextField           searchField;
    @FXML private ListView<Event>     eventListView;
    @FXML private VBox                placeholderPane;
    @FXML private ScrollPane          detailScrollPane;
    @FXML private TextArea            commentField;

    // Detail labels
    @FXML private Label detailStatus;
    @FXML private Label detailEventType;
    @FXML private Label detailTitle;
    @FXML private Label detailDate;
    @FXML private Label detailTime;
    @FXML private Label detailVenue;
    @FXML private Label detailParticipants;
    @FXML private Label detailBudget;
    @FXML private Label detailCreator;
    @FXML private Label detailDescription;
    @FXML private VBox  workflowProgressBox;

    // ── State / services ──────────────────────────────────────────────────────
    private final EventDAO     eventDAO    = new EventDAO();
    private final ApprovalDAO  approvalDAO = new ApprovalDAO();
    private final WorkflowEngine workflow  = new WorkflowEngine();
    private final AuthService  auth        = AuthService.getInstance();
    private List<Event>        allPending;
    private Event              selectedEvent;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User user = auth.getCurrentUser();
        roleLabel.setText(user.getRole().getDisplayName());

        // Load pending events for this role
        loadPendingEvents();

        // List selection listener
        eventListView.setCellFactory(lv -> new EventListCell());
        eventListView.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldVal, newVal) -> {
                if (newVal != null) showEventDetail(newVal);
            });

        // Search listener
        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterEvents());
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    private void loadPendingEvents() {
        User user = auth.getCurrentUser();
        allPending = eventDAO.findPendingForRole(user.getRole().name());
        eventListView.getItems().setAll(allPending);
        pendingCountLabel.setText("(" + allPending.size() + ")");
        if (allPending.isEmpty()) {
            showPlaceholder("No pending events.");
        }
    }

    @FXML
    private void filterEvents() {
        String q = searchField.getText().trim().toLowerCase();
        List<Event> filtered = q.isEmpty()
            ? allPending
            : allPending.stream()
                .filter(e -> e.getTitle().toLowerCase().contains(q)
                          || e.getVenue().toLowerCase().contains(q))
                .toList();
        eventListView.getItems().setAll(filtered);
    }

    // ── Event detail ──────────────────────────────────────────────────────────

    private void showEventDetail(Event event) {
        selectedEvent = event;
        // Reload fresh from DB
        event = eventDAO.findById(event.getId());
        selectedEvent = event;

        // Status badge
        detailStatus.setText(event.getStatus().getDisplayName());
        detailStatus.getStyleClass().setAll("status-badge-large", getStatusClass(event.getStatus()));
        detailEventType.setText(event.getEventType().getDisplayName());

        // Info fields
        detailTitle.setText(event.getTitle());
        detailDate.setText(event.getDate().toString());
        detailTime.setText(event.getStartTime() + " – " + event.getEndTime());
        detailVenue.setText(event.getVenue());
        detailParticipants.setText(String.valueOf(event.getExpectedParticipants()));
        detailBudget.setText("₹ " + event.getBudget().toPlainString());
        detailCreator.setText(event.getCreatedByName() != null ? event.getCreatedByName() : "—");
        detailDescription.setText(event.getDescription() != null ? event.getDescription() : "");

        // Workflow progress
        buildWorkflowProgress(event);

        // Show detail pane
        placeholderPane.setVisible(false);
        placeholderPane.setManaged(false);
        detailScrollPane.setVisible(true);
        detailScrollPane.setManaged(true);
        commentField.clear();
    }

    /** Renders the step-by-step workflow progress indicator. */
    private void buildWorkflowProgress(Event event) {
        workflowProgressBox.getChildren().clear();
        List<WorkflowEngine.WorkflowProgress> progress = workflow.getWorkflowProgress(event);

        for (WorkflowEngine.WorkflowProgress step : progress) {
            HBox row = new HBox(12);
            row.getStyleClass().addAll(step.getStatusStyleClass());
            row.setPadding(new Insets(8, 12, 8, 12));

            Label icon = new Label(step.getStatusIcon());
            icon.setStyle("-fx-font-size: 16px;");

            VBox info = new VBox(2);
            Label name = new Label(step.getStep().getDescription() != null
                ? step.getStep().getDescription() : step.getStep().getRoleName());
            name.getStyleClass().addAll("step-label", "step-label-"
                + step.getStatus().name().toLowerCase());

            info.getChildren().add(name);
            if (step.getComment() != null && !step.getComment().isEmpty()) {
                Label comment = new Label("\"" + step.getComment() + "\"");
                comment.getStyleClass().addAll("step-comment",
                    "step-comment-" + step.getStatus().name().toLowerCase());
                comment.setWrapText(true);
                info.getChildren().add(comment);
            }

            row.getChildren().addAll(icon, info);
            workflowProgressBox.getChildren().add(row);
        }
    }

    // ── Approval actions ──────────────────────────────────────────────────────

    @FXML
    private void approveEvent(ActionEvent event) {
        if (selectedEvent == null) return;
        String comments = commentField.getText().trim();
        processDecision(ApprovalStatus.APPROVED, comments);
    }

    @FXML
    private void rejectEvent(ActionEvent event) {
        if (selectedEvent == null) return;
        if (confirmAction("Reject Event",
            "Are you sure you want to REJECT \"" + selectedEvent.getTitle() + "\"?"
            + "\nThis action will stop the approval workflow.")) {
            processDecision(ApprovalStatus.REJECTED, commentField.getText().trim());
        }
    }

    @FXML
    private void requestChanges(ActionEvent event) {
        if (selectedEvent == null) return;
        String comments = commentField.getText().trim();
        if (comments.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Comments Required",
                "Please enter comments explaining what changes are needed.");
            return;
        }
        processDecision(ApprovalStatus.CHANGES_REQUESTED, comments);
    }

    private void processDecision(ApprovalStatus status, String comments) {
        try {
            User approver = auth.getCurrentUser();
            workflow.processApproval(selectedEvent, approver, status, comments);
            showAlert(Alert.AlertType.INFORMATION, "Decision Recorded",
                "Your decision has been recorded: " + status.getDisplayName());
            loadPendingEvents();
            clearDetailPane();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to process approval: " + e.getMessage());
        }
    }

    @FXML private void goBack() { App.navigateTo("Dashboard"); }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void showPlaceholder(String msg) {
        detailScrollPane.setVisible(false);
        detailScrollPane.setManaged(false);
        placeholderPane.setVisible(true);
        placeholderPane.setManaged(true);
    }

    private void clearDetailPane() {
        selectedEvent = null;
        showPlaceholder("Select an event to review");
        eventListView.getSelectionModel().clearSelection();
    }

    private boolean confirmAction(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setTitle(title);
        alert.getDialogPane().getStylesheets().add(
            getClass().getResource("/css/styles.css").toExternalForm());
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.setTitle(title);
        a.getDialogPane().getStylesheets().add(
            getClass().getResource("/css/styles.css").toExternalForm());
        a.showAndWait();
    }

    private String getStatusClass(EventStatus status) {
        return switch (status) {
            case APPROVED          -> "status-approved";
            case PENDING_APPROVAL  -> "status-pending";
            case REJECTED          -> "status-rejected";
            case CHANGES_REQUESTED -> "status-changes";
            default                -> "status-draft";
        };
    }

    // ── Custom list cell ──────────────────────────────────────────────────────

    /**
     * Custom list cell for rendering event items in the approval list.
     */
    private static class EventListCell extends ListCell<Event> {
        @Override
        protected void updateItem(Event event, boolean empty) {
            super.updateItem(event, empty);
            if (empty || event == null) {
                setGraphic(null);
            } else {
                VBox box = new VBox(4);
                box.setPadding(new Insets(4, 0, 4, 0));

                Label title = new Label(event.getTitle());
                title.setStyle("-fx-font-weight: bold; -fx-text-fill: #e2e8f0; -fx-font-size: 13px;");

                Label meta = new Label(event.getDate() + " | " + event.getVenue());
                meta.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px;");

                HBox badges = new HBox(8);
                Label statusBadge = new Label(event.getStatus().getDisplayName());
                statusBadge.setStyle("-fx-background-color: #6c63ff33; -fx-text-fill: #a78bfa;"
                    + "-fx-background-radius: 4px; -fx-padding: 2px 8px; -fx-font-size: 10px;");

                Label typeBadge = new Label(event.getEventType().getDisplayName());
                typeBadge.setStyle("-fx-background-color: #252836; -fx-text-fill: #64748b;"
                    + "-fx-background-radius: 4px; -fx-padding: 2px 8px; -fx-font-size: 10px;");

                badges.getChildren().addAll(statusBadge, typeBadge);
                box.getChildren().addAll(title, meta, badges);
                setGraphic(box);
            }
        }
    }
}
