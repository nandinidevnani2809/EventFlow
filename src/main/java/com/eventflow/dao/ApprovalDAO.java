package com.eventflow.dao;

import com.eventflow.model.Approval;
import com.eventflow.model.ApprovalStatus;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the approvals table.
 * Stores and retrieves approval decisions made by each approver.
 */
public class ApprovalDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Saves a new approval record and returns the generated ID.
     */
    public int save(Approval approval) {
        String sql = """
            INSERT INTO approvals (event_id, approver_id, role, status, comments)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, approval.getEventId());
            ps.setInt(2, approval.getApproverId());
            ps.setString(3, approval.getRole());
            ps.setString(4, approval.getStatus().name());
            ps.setString(5, approval.getComments());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error saving approval: " + e.getMessage(), e);
        }
        return -1;
    }

    /**
     * Updates an existing approval record's status and comments.
     */
    public void updateStatus(int approvalId, ApprovalStatus status, String comments) {
        String sql = "UPDATE approvals SET status = ?, comments = ?, timestamp = NOW() WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, comments);
            ps.setInt(3, approvalId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error updating approval: " + e.getMessage(), e);
        }
    }

    /**
     * Returns all approval records for a given event, ordered by step.
     * Used for rendering the workflow progress tracker.
     */
    public List<Approval> findByEvent(int eventId) {
        String sql = """
            SELECT a.*, u.name as approver_name
            FROM approvals a
            LEFT JOIN users u ON a.approver_id = u.id
            WHERE a.event_id = ?
            ORDER BY a.timestamp
            """;
        List<Approval> list = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding approvals for event: " + e.getMessage(), e);
        }
        return list;
    }

    /**
     * Returns all pending approvals assigned to a specific approver (by user ID and role).
     */
    public List<Approval> findPendingByApprover(int approverId) {
        String sql = """
            SELECT a.*, u.name as approver_name, e.title as event_title
            FROM approvals a
            LEFT JOIN users u ON a.approver_id = u.id
            LEFT JOIN events e ON a.event_id = e.id
            WHERE a.approver_id = ? AND a.status = 'PENDING'
            ORDER BY a.timestamp
            """;
        List<Approval> list = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, approverId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Approval a = mapRow(rs);
                    try { a.setEventTitle(rs.getString("event_title")); } catch (Exception ignored) {}
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding pending approvals: " + e.getMessage(), e);
        }
        return list;
    }

    /**
     * Finds an existing pending approval for a specific event+role combination.
     * Returns null if not found.
     */
    public Approval findByEventAndRole(int eventId, String role) {
        String sql = """
            SELECT a.*, u.name as approver_name
            FROM approvals a
            LEFT JOIN users u ON a.approver_id = u.id
            WHERE a.event_id = ? AND a.role = ? AND a.status = 'PENDING'
            LIMIT 1
            """;
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setString(2, role);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding approval by event and role: " + e.getMessage(), e);
        }
        return null;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private Approval mapRow(ResultSet rs) throws SQLException {
        Approval a = new Approval();
        a.setId(rs.getInt("id"));
        a.setEventId(rs.getInt("event_id"));
        a.setApproverId(rs.getInt("approver_id"));
        a.setRole(rs.getString("role"));
        a.setStatus(ApprovalStatus.valueOf(rs.getString("status")));
        a.setComments(rs.getString("comments"));
        Timestamp ts = rs.getTimestamp("timestamp");
        if (ts != null) a.setTimestamp(ts.toLocalDateTime());
        try { a.setApproverName(rs.getString("approver_name")); } catch (Exception ignored) {}
        return a;
    }
}
