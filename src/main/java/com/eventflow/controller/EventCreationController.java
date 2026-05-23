package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.dao.EventDAO;
import com.eventflow.model.*;
import com.eventflow.service.AuthService;
import com.eventflow.service.ConflictDetectionService;
import com.eventflow.service.WorkflowEngine;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for the Event Creation/Edit form.
 *
 * Handles:
 *  - Form validation
 *  - Conflict detection (live check + pre-submit check)
 *  - Save as Draft
 *  - Submit for Approval (triggers WorkflowEngine)
 *  - Edit mode when event is in CHANGES_REQUESTED state
 */
public class EventCreationController implements Initializable {

    // ── FXML ──────────────────────────────────────────────────────────────────
    @FXML private TextField   titleField;
    @FXML private TextArea    descField;
    @FXML private ComboBox<String> eventTypeCombo;
    @FXML private TextField   participantsField;
    @FXML private TextField   budgetField;
    @FXML private TextField   venueField;
    @FXML private DatePicker  datePicker;
    @FXML private TextField   startTimeField;
    @FXML private TextField   endTimeField;
    @FXML private Label       lateNightHint;
    @FXML private HBox        conflictAlert;
    @FXML private Label       conflictDetail;
    @FXML private Label       availabilityLabel;
    @FXML private Label       formErrorLabel;

    // ── Services ──────────────────────────────────────────────────────────────
    private final EventDAO               eventDAO   = new EventDAO();
    private final ConflictDetectionService conflict  = new ConflictDetectionService();
    private final WorkflowEngine         workflow   = new WorkflowEngine();
    private final AuthService            auth       = AuthService.getInstance();

    // Edit mode: if non-null, editing an existing CHANGES_REQUESTED event
    private Event editingEvent = null;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Populate event type dropdown
        eventTypeCombo.getItems().addAll("NORMAL", "HOSTEL", "LATE_NIGHT");
        eventTypeCombo.setValue("NORMAL");

        // Show late-night hint when end time > 20:00
        endTimeField.textProperty().addListener((obs, oldVal, newVal) -> {
            try {
                LocalTime end = LocalTime.parse(newVal);
                boolean isLate = end.isAfter(LocalTime.of(20, 0));
                lateNightHint.setVisible(isLate);
                lateNightHint.setManaged(isLate);
            } catch (Exception ignored) {}
        });

        // If App passed an event to edit, pre-fill the form
        if (App.getEditingEvent() != null) {
            editingEvent = App.getEditingEvent();
            prefillForm(editingEvent);
            App.clearEditingEvent();
        }
    }

    /** Pre-fills the form with an existing event's data (edit mode). */
    private void prefillForm(Event e) {
        titleField.setText(e.getTitle());
        descField.setText(e.getDescription());
        eventTypeCombo.setValue(e.getEventType().name());
        participantsField.setText(String.valueOf(e.getExpectedParticipants()));
        budgetField.setText(e.getBudget().toPlainString());
        venueField.setText(e.getVenue());
        datePicker.setValue(e.getDate());
        startTimeField.setText(e.getStartTime().toString());
        endTimeField.setText(e.getEndTime().toString());
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    /** Real-time conflict check button. */
    @FXML
    private void checkConflict(ActionEvent event) {
        try {
            EventFormData data = collectFormData(false);
            int excludeId = (editingEvent != null) ? editingEvent.getId() : -1;
            List<Event> conflicts = conflict.getConflicts(
                data.date, data.venue, data.startTime, data.endTime, excludeId);

            if (conflicts.isEmpty()) {
                availabilityLabel.setText("✔ Venue is available for selected time slot.");
                availabilityLabel.setStyle("-fx-text-fill: #4ade80;");
                hideConflictAlert();
            } else {
                Event blocker = conflicts.get(0);
                String msg = "Blocked by: \"" + blocker.getTitle() + "\""
                    + " (" + blocker.getStartTime() + " – " + blocker.getEndTime() + ")";
                availabilityLabel.setText("✘ Conflict detected!");
                availabilityLabel.setStyle("-fx-text-fill: #f87171;");
                showConflictAlert(msg);
            }
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
        }
    }

    /** Saves the event as a DRAFT without submitting to workflow. */
    @FXML
    private void saveDraft(ActionEvent event) {
        try {
            EventFormData data = collectFormData(true);
            Event e = buildEvent(data, EventStatus.DRAFT);
            if (editingEvent != null) {
                e.setId(editingEvent.getId());
                e.setCreatedBy(editingEvent.getCreatedBy());
                eventDAO.update(e);
            } else {
                e.setCreatedBy(auth.getCurrentUser().getId());
                eventDAO.save(e);
            }
            showSuccess("Event saved as Draft.");
            App.navigateTo("Dashboard");
        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
        }
    }

    /** Validates, conflict-checks, saves, and submits the event for approval. */
    @FXML
    private void submitEvent(ActionEvent event) {
        clearErrors();
        try {
            EventFormData data = collectFormData(true);

            // Conflict check before submitting
            int excludeId = (editingEvent != null) ? editingEvent.getId() : -1;
            boolean hasConflict = conflict.hasConflict(
                data.date, data.venue, data.startTime, data.endTime, excludeId);

            if (hasConflict) {
                List<Event> conflicts = conflict.getConflicts(
                    data.date, data.venue, data.startTime, data.endTime, excludeId);
                Event blocker = conflicts.get(0);
                showConflictAlert("\"" + blocker.getTitle() + "\" is already booked at this venue from "
                    + blocker.getStartTime() + " to " + blocker.getEndTime());
                showFormError("⚠ Time slot already booked! Please choose a different venue or time.");
                return;
            }

            // Build and save/update event
            Event e = buildEvent(data, EventStatus.PENDING_APPROVAL);
            if (editingEvent != null) {
                e.setId(editingEvent.getId());
                e.setCreatedBy(editingEvent.getCreatedBy());
                eventDAO.update(e);
                // Submit through workflow engine (re-submit)
                workflow.submitEvent(e);
            } else {
                e.setCreatedBy(auth.getCurrentUser().getId());
                int newId = eventDAO.save(e);
                e.setId(newId);
                // Start workflow
                workflow.submitEvent(e);
            }

            showSuccess("Event submitted for approval!");
            App.navigateTo("Dashboard");

        } catch (IllegalArgumentException e) {
            showFormError(e.getMessage());
        }
    }

    @FXML
    private void goBack(ActionEvent event) {
        App.navigateTo("Dashboard");
    }

    // ── Form data collection & validation ─────────────────────────────────────

    private EventFormData collectFormData(boolean strict) {
        EventFormData d = new EventFormData();

        d.title = titleField.getText().trim();
        if (strict && d.title.isEmpty())
            throw new IllegalArgumentException("Event title is required.");

        d.description = descField.getText().trim();

        String typeStr = eventTypeCombo.getValue();
        if (strict && typeStr == null)
            throw new IllegalArgumentException("Event type is required.");
        d.eventType = EventType.valueOf(typeStr != null ? typeStr : "NORMAL");

        // Participants
        String partStr = participantsField.getText().trim();
        if (!partStr.isEmpty()) {
            try { d.expectedParticipants = Integer.parseInt(partStr); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid participant count."); }
        }

        // Budget
        String budgetStr = budgetField.getText().trim();
        if (budgetStr.isEmpty()) budgetStr = "0";
        try { d.budget = new BigDecimal(budgetStr); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid budget amount."); }

        d.venue = venueField.getText().trim();
        if (strict && d.venue.isEmpty())
            throw new IllegalArgumentException("Venue is required.");

        // Date
        d.date = datePicker.getValue();
        if (strict && d.date == null)
            throw new IllegalArgumentException("Event date is required.");

        // Time
        try {
            String st = startTimeField.getText().trim();
            String et = endTimeField.getText().trim();
            if (strict && (st.isEmpty() || et.isEmpty()))
                throw new IllegalArgumentException("Start and end times are required.");
            if (!st.isEmpty()) d.startTime = LocalTime.parse(st);
            if (!et.isEmpty()) d.endTime   = LocalTime.parse(et);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid time format. Use HH:MM (e.g. 14:30).");
        }

        if (strict && d.startTime != null && d.endTime != null) {
            String timeError = conflict.validateTimes(d.date, d.startTime, d.endTime);
            if (timeError != null) throw new IllegalArgumentException(timeError);
        }

        return d;
    }

    private Event buildEvent(EventFormData d, EventStatus status) {
        Event e = new Event();
        e.setTitle(d.title);
        e.setDescription(d.description);
        e.setDate(d.date);
        e.setStartTime(d.startTime);
        e.setEndTime(d.endTime);
        e.setVenue(d.venue);
        e.setExpectedParticipants(d.expectedParticipants);
        e.setBudget(d.budget);
        e.setEventType(d.eventType);
        e.setStatus(status);
        e.setCurrentStep(0);
        return e;
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private void showConflictAlert(String detail) {
        conflictDetail.setText(detail);
        conflictAlert.setVisible(true);
        conflictAlert.setManaged(true);
    }

    private void hideConflictAlert() {
        conflictAlert.setVisible(false);
        conflictAlert.setManaged(false);
    }

    private void showFormError(String msg) {
        formErrorLabel.setText(msg);
        formErrorLabel.setVisible(true);
        formErrorLabel.setManaged(true);
    }

    private void showSuccess(String msg) {
        formErrorLabel.setText(msg);
        formErrorLabel.setStyle("-fx-text-fill: #4ade80;");
        formErrorLabel.setVisible(true);
        formErrorLabel.setManaged(true);
    }

    private void clearErrors() {
        hideConflictAlert();
        formErrorLabel.setVisible(false);
        formErrorLabel.setManaged(false);
        availabilityLabel.setText("");
    }

    // ── Inner: form data holder ───────────────────────────────────────────────

    private static class EventFormData {
        String title = "";
        String description = "";
        EventType eventType = EventType.NORMAL;
        int expectedParticipants = 0;
        BigDecimal budget = BigDecimal.ZERO;
        String venue = "";
        LocalDate date;
        LocalTime startTime;
        LocalTime endTime;
    }
}
