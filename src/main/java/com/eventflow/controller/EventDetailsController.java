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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for the Event Details screen.
 *
 * Shows all event information + step-by-step workflow tracker.
 * Club Heads can edit and resubmit events in CHANGES_REQUESTED state.
 */
public class EventDetailsController implements Initializable {

    // ── FXML ──────────────────────────────────────────────────────────────────
    @FXML private Label statusBadge;
    @FXML private Label eventTypeBadge;
    @FXML private Label titleLabel;
    @FXML private Label dateLabel;
    @FXML private Label timeLabel;
    @FXML private Label venueLabel;
    @FXML private Label participantsLabel;
    @FXML private Label budgetLabel;
    @FXML private Label creatorLabel;
    @FXML private Label submittedLabel;
    @FXML private Label descLabel;
    @FXML private VBox  workflowStepsBox;
    @FXML private VBox  approvalHistoryBox;
    @FXML private HBox  editButtonsBox;

    // ── State ─────────────────────────────────────────────────────────────────
    private Event currentEvent;
    private final EventDAO     eventDAO    = new EventDAO();
    private final ApprovalDAO  approvalDAO = new ApprovalDAO();
    private final WorkflowEngine workflow  = new WorkflowEngine();
    private final AuthService  auth        = AuthService.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // The event is passed via App.setViewingEvent()
        currentEvent = App.getViewingEvent();
        if (currentEvent != null) {
            // Reload fresh copy
            currentEvent = eventDAO.findById(currentEvent.getId());
            populateDetails();
        }
    }

    // ── Data population ───────────────────────────────────────────────────────

    private void populateDetails() {
        Event e = currentEvent;
        User currentUser = auth.getCurrentUser();

        // Status badge
        statusBadge.setText(e.getStatus().getDisplayName());
        statusBadge.getStyleClass().setAll("status-badge-large", getStatusClass(e.getStatus()));
        eventTypeBadge.setText(e.getEventType().getDisplayName());

        // Text fields
        titleLabel.setText(e.getTitle());
        dateLabel.setText(e.getDate().toString());
        timeLabel.setText(e.getStartTime() + " – " + e.getEndTime());
        venueLabel.setText(e.getVenue());
        participantsLabel.setText(String.valueOf(e.getExpectedParticipants()));
        budgetLabel.setText("₹ " + e.getBudget().toPlainString()
            + (e.hasBudget() ? "" : "  (No Budget)"));
        creatorLabel.setText(e.getCreatedByName() != null ? e.getCreatedByName() : "—");
        if (e.getCreatedAt() != null) {
            submittedLabel.setText(e.getCreatedAt().format(
                DateTimeFormatter.ofPattern("MMM d, yyyy  HH:mm")));
        }
        descLabel.setText(e.getDescription() != null ? e.getDescription() : "No description provided.");

        // Edit button: visible if this user is the creator and status is CHANGES_REQUESTED
        boolean canEdit = currentUser.getRole() == UserRole.CLUB_HEAD
            && e.getCreatedBy() == currentUser.getId()
            && e.getStatus() == EventStatus.CHANGES_REQUESTED;
        editButtonsBox.setVisible(canEdit);
        editButtonsBox.setManaged(canEdit);

        // Workflow steps
        buildWorkflowSteps();

        // Approval history
        buildApprovalHistory();
    }

    /** Builds the step-by-step workflow tracker on the right panel. */
    private void buildWorkflowSteps() {
        workflowStepsBox.getChildren().clear();
        List<WorkflowEngine.WorkflowProgress> progress = workflow.getWorkflowProgress(currentEvent);

        for (WorkflowEngine.WorkflowProgress step : progress) {
            HBox row = new HBox(12);
            row.getStyleClass().addAll(step.getStatusStyleClass());
            row.setPadding(new Insets(8, 12, 8, 12));

            Label icon = new Label(step.getStatusIcon());
            icon.setStyle("-fx-font-size: 16px; -fx-min-width: 20;");

            VBox info = new VBox(2);
            String descText = step.getStep().getDescription() != null
                ? step.getStep().getDescription() : step.getStep().getRoleName();
            Label name = new Label(descText);
            name.getStyleClass().addAll("step-label",
                "step-label-" + step.getStatus().name().toLowerCase());
            name.setWrapText(true);
            info.getChildren().add(name);

            if (step.getApproverName() != null && !step.getApproverName().isEmpty()) {
                Label by = new Label("by " + step.getApproverName());
                by.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b;");
                info.getChildren().add(by);
            }

            if (step.getComment() != null && !step.getComment().isEmpty()) {
                Label comment = new Label("\"" + step.getComment() + "\"");
                comment.getStyleClass().addAll("step-comment",
                    "step-comment-" + step.getStatus().name().toLowerCase());
                comment.setWrapText(true);
                info.getChildren().add(comment);
            }

            row.getChildren().addAll(icon, info);
            workflowStepsBox.getChildren().add(row);
        }
    }

    /** Builds the approval history cards. */
    private void buildApprovalHistory() {
        approvalHistoryBox.getChildren().clear();
        List<Approval> approvals = approvalDAO.findByEvent(currentEvent.getId());

        if (approvals.isEmpty()) {
            Label none = new Label("No approval history yet.");
            none.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px;");
            approvalHistoryBox.getChildren().add(none);
            return;
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d  HH:mm");
        for (Approval a : approvals) {
            VBox card = new VBox(4);
            card.getStyleClass().add("approval-history-card");
            card.setPadding(new Insets(10, 12, 10, 12));

            HBox header = new HBox(8);
            Label role = new Label(a.getRole().replace("_", " "));
            role.setStyle("-fx-font-weight: bold; -fx-text-fill: #94a3b8; -fx-font-size: 12px;");
            Label status = new Label(a.getStatus().getDisplayName());
            status.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: "
                + getStatusColor(a.getStatus()) + ";");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            String timeStr = a.getTimestamp() != null ? a.getTimestamp().format(fmt) : "";
            Label time = new Label(timeStr);
            time.setStyle("-fx-font-size: 10px; -fx-text-fill: #475569;");
            header.getChildren().addAll(role, status, spacer, time);

            card.getChildren().add(header);

            if (a.getApproverName() != null) {
                Label approver = new Label("by " + a.getApproverName());
                approver.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                card.getChildren().add(approver);
            }

            if (a.getComments() != null && !a.getComments().isEmpty()) {
                Label comment = new Label("\"" + a.getComments() + "\"");
                comment.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8; -fx-font-style: italic;");
                comment.setWrapText(true);
                card.getChildren().add(comment);
            }

            approvalHistoryBox.getChildren().add(card);
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    @FXML
    private void editEvent(ActionEvent e) {
        App.setEditingEvent(currentEvent);
        App.navigateTo("EventCreation");
    }

    @FXML
    private void goBack(ActionEvent e) {
        App.clearViewingEvent();
        App.navigateTo("Dashboard");
    }

    // ── Style helpers ─────────────────────────────────────────────────────────

    private String getStatusClass(EventStatus status) {
        return switch (status) {
            case APPROVED          -> "status-approved";
            case PENDING_APPROVAL  -> "status-pending";
            case REJECTED          -> "status-rejected";
            case CHANGES_REQUESTED -> "status-changes";
            default                -> "status-draft";
        };
    }

    private String getStatusColor(ApprovalStatus status) {
        return switch (status) {
            case APPROVED          -> "#4ade80";
            case REJECTED          -> "#f87171";
            case CHANGES_REQUESTED -> "#60a5fa";
            default                -> "#fbbf24";
        };
    }
}
