package com.eventflow.service;

import com.eventflow.dao.*;
import com.eventflow.model.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The core workflow engine for the event approval system.
 *
 * WORKFLOW LOGIC:
 *   1. Load all workflow steps from DB (ordered by step_order)
 *   2. Filter steps that apply to this event (conditional steps)
 *   3. On event submission: set status=PENDING_APPROVAL, current_step=first applicable step
 *   4. On approval: advance to next applicable step, or mark APPROVED if done
 *   5. On rejection: mark REJECTED, stop workflow
 *   6. On changes_requested: set status=CHANGES_REQUESTED, reset to step 0 (back to Club Head)
 *
 * CONDITIONAL STEP LOGIC:
 *   - BUDGET_GT_ZERO: Treasurer (step 2) and Accounts (step 6) only if budget > 0
 *   - LATE_OR_HOSTEL: Rector (step 7) only if event is late-night or hostel
 */
public class WorkflowEngine {

    private final WorkflowStepDAO workflowStepDAO;
    private final EventDAO eventDAO;
    private final ApprovalDAO approvalDAO;
    private final UserDAO userDAO;
    private final NotificationService notificationService;

    public WorkflowEngine() {
        this.workflowStepDAO = new WorkflowStepDAO();
        this.eventDAO = new EventDAO();
        this.approvalDAO = new ApprovalDAO();
        this.userDAO = new UserDAO();
        this.notificationService = new NotificationService();
    }

    // ── Submission ────────────────────────────────────────────────────────────

    /**
     * Submits an event for approval.
     * Sets the event's status to PENDING_APPROVAL and current_step to the first
     * applicable workflow step, then notifies the first approver.
     *
     * @param event the event to submit (must already be saved)
     */
    public void submitEvent(Event event) {
        // Get ordered list of applicable steps for this event
        List<WorkflowStep> steps = getApplicableSteps(event);
        if (steps.isEmpty()) {
            // No steps needed – auto-approve (shouldn't happen in practice)
            eventDAO.updateStatusAndStep(event.getId(), EventStatus.APPROVED, 0);
            return;
        }

        // Set status and first step
        WorkflowStep firstStep = steps.get(0);
        eventDAO.updateStatusAndStep(event.getId(), EventStatus.PENDING_APPROVAL, firstStep.getStepOrder());
        event.setStatus(EventStatus.PENDING_APPROVAL);
        event.setCurrentStep(firstStep.getStepOrder());

        // Create PENDING approval record for first approver
        createPendingApprovalRecord(event, firstStep);

        // Notify first approver(s)
        notificationService.notifyRole(firstStep.getRoleName(),
            "New event pending your approval: \"" + event.getTitle() + "\"");

        System.out.println("[Workflow] Event submitted. First step: " + firstStep.getRoleName());
    }

    // ── Processing Approvals ──────────────────────────────────────────────────

    /**
     * Processes an approval decision by an approver.
     *
     * @param event      the event being reviewed
     * @param approver   the user making the decision
     * @param status     APPROVED, REJECTED, or CHANGES_REQUESTED
     * @param comments   optional comments from the approver
     */
    public void processApproval(Event event, User approver,
                                 ApprovalStatus status, String comments) {

        // Find and update the pending approval record for this role
        Approval existing = approvalDAO.findByEventAndRole(
            event.getId(), approver.getRole().name());

        if (existing != null) {
            approvalDAO.updateStatus(existing.getId(), status, comments);
        } else {
            // Create new approval record
            Approval newApproval = new Approval(
                event.getId(), approver.getId(),
                approver.getRole().name(), status, comments);
            approvalDAO.save(newApproval);
        }

        System.out.println("[Workflow] " + approver.getRole() + " → " + status + " event #" + event.getId());

        switch (status) {
            case APPROVED        -> handleApproved(event, approver);
            case REJECTED        -> handleRejected(event, approver, comments);
            case CHANGES_REQUESTED -> handleChangesRequested(event, approver, comments);
            default -> {}
        }
    }

    // ── Private Handlers ──────────────────────────────────────────────────────

    /**
     * Handles an APPROVED decision: advances to the next applicable step,
     * or marks the event as fully APPROVED if all steps are done.
     */
    private void handleApproved(Event event, User approver) {
        List<WorkflowStep> steps = getApplicableSteps(event);
        int currentOrder = event.getCurrentStep();

        // Find the next step after the current one
        WorkflowStep nextStep = null;
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).getStepOrder() == currentOrder
                    && i + 1 < steps.size()) {
                nextStep = steps.get(i + 1);
                break;
            }
        }

        if (nextStep == null) {
            // All steps completed → APPROVED
            eventDAO.updateStatusAndStep(event.getId(), EventStatus.APPROVED, currentOrder);
            notificationService.notifyUser(event.getCreatedBy(),
                "🎉 Your event \"" + event.getTitle() + "\" has been fully APPROVED!");
            System.out.println("[Workflow] Event #" + event.getId() + " FULLY APPROVED.");
        } else {
            // Advance to next step
            eventDAO.updateStatusAndStep(event.getId(), EventStatus.PENDING_APPROVAL, nextStep.getStepOrder());
            event.setCurrentStep(nextStep.getStepOrder());

            // Create pending approval record for next approver
            createPendingApprovalRecord(event, nextStep);

            // Notify next approver
            notificationService.notifyRole(nextStep.getRoleName(),
                "Event \"" + event.getTitle() + "\" requires your approval (Step "
                + nextStep.getStepOrder() + ": " + nextStep.getDescription() + ")");

            System.out.println("[Workflow] Advancing to step: " + nextStep.getRoleName());
        }
    }

    /**
     * Handles a REJECTED decision: stops the workflow and notifies the Club Head.
     */
    private void handleRejected(Event event, User approver, String comments) {
        eventDAO.updateStatusAndStep(event.getId(), EventStatus.REJECTED, event.getCurrentStep());
        notificationService.notifyUser(event.getCreatedBy(),
            "❌ Your event \"" + event.getTitle() + "\" was REJECTED by "
            + approver.getRole().getDisplayName()
            + (comments != null && !comments.isEmpty() ? ". Reason: " + comments : "."));
        System.out.println("[Workflow] Event #" + event.getId() + " REJECTED.");
    }

    /**
     * Handles a CHANGES_REQUESTED decision: sends the event back to the Club Head.
     */
    private void handleChangesRequested(Event event, User approver, String comments) {
        eventDAO.updateStatusAndStep(event.getId(), EventStatus.CHANGES_REQUESTED, 0);
        notificationService.notifyUser(event.getCreatedBy(),
            "🔄 Changes requested for your event \"" + event.getTitle() + "\" by "
            + approver.getRole().getDisplayName()
            + (comments != null && !comments.isEmpty() ? ": " + comments : "."));
        System.out.println("[Workflow] Event #" + event.getId() + " sent back for changes.");
    }

    // ── Step Computation ──────────────────────────────────────────────────────

    /**
     * Returns the filtered list of workflow steps that apply to this event.
     * This filters out conditional steps based on budget and event type.
     *
     * @param event the event to evaluate
     * @return ordered list of applicable workflow steps
     */
    public List<WorkflowStep> getApplicableSteps(Event event) {
        List<WorkflowStep> allSteps = workflowStepDAO.findAll();
        List<WorkflowStep> applicable = new ArrayList<>();
        for (WorkflowStep step : allSteps) {
            if (step.appliesTo(event)) {
                applicable.add(step);
            }
        }
        return applicable;
    }

    /**
     * Returns the display-friendly workflow progress for a given event.
     * Each entry is a WorkflowProgress bean containing the step name and its status.
     */
    public List<WorkflowProgress> getWorkflowProgress(Event event) {
        List<WorkflowStep> applicable = getApplicableSteps(event);
        List<Approval> approvals = approvalDAO.findByEvent(event.getId());
        int currentStep = event.getCurrentStep();
        EventStatus eventStatus = event.getStatus();

        List<WorkflowProgress> progress = new ArrayList<>();
        for (WorkflowStep step : applicable) {
            // Find the approval record for this role
            Approval match = approvals.stream()
                .filter(a -> a.getRole().equals(step.getRoleName()))
                .findFirst().orElse(null);

            WorkflowProgress.StepStatus stepStatus;
            if (match != null) {
                stepStatus = switch (match.getStatus()) {
                    case APPROVED          -> WorkflowProgress.StepStatus.APPROVED;
                    case REJECTED          -> WorkflowProgress.StepStatus.REJECTED;
                    case CHANGES_REQUESTED -> WorkflowProgress.StepStatus.CHANGES_REQUESTED;
                    default                -> WorkflowProgress.StepStatus.PENDING;
                };
            } else if (step.getStepOrder() == currentStep
                    && eventStatus == EventStatus.PENDING_APPROVAL) {
                stepStatus = WorkflowProgress.StepStatus.CURRENT;
            } else if (step.getStepOrder() > currentStep
                    && eventStatus == EventStatus.PENDING_APPROVAL) {
                stepStatus = WorkflowProgress.StepStatus.LOCKED;
            } else {
                stepStatus = WorkflowProgress.StepStatus.LOCKED;
            }

            String approverName = match != null ? match.getApproverName() : null;
            String comment = match != null ? match.getComments() : null;
            progress.add(new WorkflowProgress(step, stepStatus, approverName, comment));
        }
        return progress;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Creates a PENDING approval record for the approver(s) of the given step.
     * Picks the first user found with the matching role.
     */
    private void createPendingApprovalRecord(Event event, WorkflowStep step) {
        List<User> approvers = userDAO.findByRole(
            com.eventflow.model.UserRole.valueOf(step.getRoleName()));
        if (approvers.isEmpty()) {
            System.err.println("[Workflow] WARNING: No user found with role " + step.getRoleName());
            return;
        }
        User firstApprover = approvers.get(0);
        Approval approval = new Approval(
            event.getId(), firstApprover.getId(),
            step.getRoleName(), ApprovalStatus.PENDING, null);
        approvalDAO.save(approval);
    }

    // ── Inner class: WorkflowProgress ─────────────────────────────────────────

    /**
     * A value object representing the progress of one step for display in the UI.
     */
    public static class WorkflowProgress {

        public enum StepStatus { APPROVED, REJECTED, CHANGES_REQUESTED, CURRENT, PENDING, LOCKED }

        private final WorkflowStep step;
        private final StepStatus status;
        private final String approverName;
        private final String comment;

        public WorkflowProgress(WorkflowStep step, StepStatus status,
                                 String approverName, String comment) {
            this.step = step;
            this.status = status;
            this.approverName = approverName;
            this.comment = comment;
        }

        public WorkflowStep getStep()       { return step; }
        public StepStatus getStatus()       { return status; }
        public String getApproverName()     { return approverName; }
        public String getComment()          { return comment; }

        /** Returns a display emoji/symbol for the status. */
        public String getStatusIcon() {
            return switch (status) {
                case APPROVED          -> "✔";
                case REJECTED          -> "✘";
                case CHANGES_REQUESTED -> "↩";
                case CURRENT           -> "⏳";
                case PENDING, LOCKED   -> "🔒";
            };
        }

        /** Color style class for UI */
        public String getStatusStyleClass() {
            return switch (status) {
                case APPROVED          -> "step-approved";
                case REJECTED          -> "step-rejected";
                case CHANGES_REQUESTED -> "step-changes";
                case CURRENT           -> "step-current";
                case PENDING, LOCKED   -> "step-locked";
            };
        }
    }
}
