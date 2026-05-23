package com.eventflow.dao;

import com.eventflow.model.WorkflowStep;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the workflow_steps table.
 * Loads the ordered workflow steps that define the approval chain.
 */
public class WorkflowStepDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Returns all workflow steps ordered by step_order.
     */
    public List<WorkflowStep> findAll() {
        String sql = "SELECT id, role_name, step_order, condition_type, description "
                   + "FROM workflow_steps ORDER BY step_order";
        List<WorkflowStep> steps = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                steps.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error loading workflow steps: " + e.getMessage(), e);
        }
        return steps;
    }

    /**
     * Returns a single workflow step by its role name.
     */
    public WorkflowStep findByRole(String roleName) {
        String sql = "SELECT id, role_name, step_order, condition_type, description "
                   + "FROM workflow_steps WHERE role_name = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding workflow step by role: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Returns a single workflow step by its step_order.
     */
    public WorkflowStep findByOrder(int stepOrder) {
        String sql = "SELECT id, role_name, step_order, condition_type, description "
                   + "FROM workflow_steps WHERE step_order = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, stepOrder);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding workflow step by order: " + e.getMessage(), e);
        }
        return null;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private WorkflowStep mapRow(ResultSet rs) throws SQLException {
        return new WorkflowStep(
            rs.getInt("id"),
            rs.getString("role_name"),
            rs.getInt("step_order"),
            rs.getString("condition_type"),
            rs.getString("description")
        );
    }
}
