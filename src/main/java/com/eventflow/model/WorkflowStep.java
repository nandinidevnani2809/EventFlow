package com.eventflow.model;

/**
 * Represents a step in the workflow approval chain.
 * Steps are loaded from the database and applied conditionally based on the event.
 */
public class WorkflowStep {
    private int id;
    private String roleName;
    private int stepOrder;
    private String conditionType;  // null=always, 'BUDGET_GT_ZERO', 'LATE_OR_HOSTEL'
    private String description;

    public WorkflowStep() {}

    public WorkflowStep(int id, String roleName, int stepOrder, String conditionType, String description) {
        this.id = id;
        this.roleName = roleName;
        this.stepOrder = stepOrder;
        this.conditionType = conditionType;
        this.description = description;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getId()              { return id; }
    public String getRoleName()     { return roleName; }
    public int getStepOrder()       { return stepOrder; }
    public String getConditionType(){ return conditionType; }
    public String getDescription()  { return description; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setId(int id)                       { this.id = id; }
    public void setRoleName(String roleName)        { this.roleName = roleName; }
    public void setStepOrder(int stepOrder)         { this.stepOrder = stepOrder; }
    public void setConditionType(String t)          { this.conditionType = t; }
    public void setDescription(String description)  { this.description = description; }

    /**
     * Evaluates whether this step applies to the given event.
     * @param event the event being processed
     * @return true if this step should be included
     */
    public boolean appliesTo(Event event) {
        if (conditionType == null || conditionType.isEmpty()) {
            return true; // Always included
        }
        switch (conditionType) {
            case "BUDGET_GT_ZERO":
                return event.hasBudget();
            case "LATE_OR_HOSTEL":
                return event.requiresRector();
            default:
                return true;
        }
    }

    @Override
    public String toString() {
        return "Step " + stepOrder + ": " + roleName
               + (conditionType != null ? " [" + conditionType + "]" : "");
    }
}
