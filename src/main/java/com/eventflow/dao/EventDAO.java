package com.eventflow.dao;

import com.eventflow.model.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for the events table.
 * Includes CRUD operations and the critical conflict detection query.
 */
public class EventDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    /**
     * Saves a new event and returns the generated ID.
     */
    public int save(Event event) {
        String sql = """
            INSERT INTO events
              (title, description, date, start_time, end_time, venue,
               expected_participants, budget, event_type, status, created_by, current_step)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = getConn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, event.getTitle());
            ps.setString(2, event.getDescription());
            ps.setDate(3, Date.valueOf(event.getDate()));
            ps.setTime(4, Time.valueOf(event.getStartTime()));
            ps.setTime(5, Time.valueOf(event.getEndTime()));
            ps.setString(6, event.getVenue());
            ps.setInt(7, event.getExpectedParticipants());
            ps.setBigDecimal(8, event.getBudget());
            ps.setString(9, event.getEventType().name());
            ps.setString(10, event.getStatus().name());
            ps.setInt(11, event.getCreatedBy());
            ps.setInt(12, event.getCurrentStep());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error saving event: " + e.getMessage(), e);
        }
        return -1;
    }

    // ── READ ──────────────────────────────────────────────────────────────────

    /**
     * Finds an event by its ID, joining the creator's name.
     */
    public Event findById(int id) {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            WHERE e.id = ?
            """;
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error finding event by id: " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Returns all events created by a specific user.
     */
    public List<Event> findByCreator(int userId) {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            WHERE e.created_by = ?
            ORDER BY e.date DESC, e.start_time DESC
            """;
        return queryList(sql, ps -> ps.setInt(1, userId));
    }

    /**
     * Returns all events in the system (for admin/calendar).
     */
    public List<Event> findAll() {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            ORDER BY e.date DESC, e.start_time
            """;
        return queryList(sql, ps -> {});
    }

    /**
     * Returns events for a specific month (used by calendar view).
     * @param year  the year
     * @param month the month (1-12)
     */
    public List<Event> findByMonth(int year, int month) {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            WHERE YEAR(e.date) = ? AND MONTH(e.date) = ?
            ORDER BY e.date, e.start_time
            """;
        return queryList(sql, ps -> {
            ps.setInt(1, year);
            ps.setInt(2, month);
        });
    }

    /**
     * Returns approved events for a specific date (used by calendar day-click).
     */
    public List<Event> findByDate(LocalDate date) {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            WHERE e.date = ?
            ORDER BY e.start_time
            """;
        return queryList(sql, ps -> ps.setDate(1, Date.valueOf(date)));
    }

    /**
     * Returns events currently pending approval by a specific role.
     * "Pending" means the event is at the step matching this role's step_order.
     */
    public List<Event> findPendingForRole(String roleName) {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            INNER JOIN workflow_steps ws ON ws.role_name = ? AND ws.step_order = e.current_step
            WHERE e.status = 'PENDING_APPROVAL'
            ORDER BY e.date, e.start_time
            """;
        return queryList(sql, ps -> ps.setString(1, roleName));
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────

    /**
     * Updates the status and current workflow step of an event.
     */
    public void updateStatusAndStep(int eventId, EventStatus status, int step) {
        String sql = "UPDATE events SET status = ?, current_step = ? WHERE id = ?";
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, step);
            ps.setInt(3, eventId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error updating event status: " + e.getMessage(), e);
        }
    }

    /**
     * Updates a full event record (for "changes requested" edits by Club Head).
     */
    public void update(Event event) {
        String sql = """
            UPDATE events SET
              title = ?, description = ?, date = ?, start_time = ?, end_time = ?,
              venue = ?, expected_participants = ?, budget = ?, event_type = ?,
              status = ?, current_step = ?
            WHERE id = ?
            """;
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setString(1, event.getTitle());
            ps.setString(2, event.getDescription());
            ps.setDate(3, Date.valueOf(event.getDate()));
            ps.setTime(4, Time.valueOf(event.getStartTime()));
            ps.setTime(5, Time.valueOf(event.getEndTime()));
            ps.setString(6, event.getVenue());
            ps.setInt(7, event.getExpectedParticipants());
            ps.setBigDecimal(8, event.getBudget());
            ps.setString(9, event.getEventType().name());
            ps.setString(10, event.getStatus().name());
            ps.setInt(11, event.getCurrentStep());
            ps.setInt(12, event.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error updating event: " + e.getMessage(), e);
        }
    }

    // ── CONFLICT DETECTION ────────────────────────────────────────────────────

    /**
     * Checks if an event would conflict with any existing approved or pending event
     * at the same venue on the same date with overlapping time.
     *
     * SQL Logic:
     *   Two time intervals [s1,e1] and [s2,e2] overlap iff: s1 < e2 AND e1 > s2
     *
     * @param date        the event date
     * @param venue       the event venue
     * @param startTime   the proposed start time
     * @param endTime     the proposed end time
     * @param excludeId   event ID to exclude (use -1 for new events, or the event's own ID when editing)
     * @return true if a conflict exists
     */
    public boolean hasConflict(LocalDate date, String venue,
                                LocalTime startTime, LocalTime endTime,
                                int excludeId) {
        String sql = """
            SELECT COUNT(*) FROM events
            WHERE date = ?
              AND venue = ?
              AND id != ?
              AND status NOT IN ('REJECTED', 'DRAFT')
              AND (start_time < ? AND end_time > ?)
            """;
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.setString(2, venue);
            ps.setInt(3, excludeId);
            ps.setTime(4, Time.valueOf(endTime));    // existing.start_time < new.end_time
            ps.setTime(5, Time.valueOf(startTime));  // existing.end_time   > new.start_time
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error checking conflict: " + e.getMessage(), e);
        }
        return false;
    }

    /**
     * Returns the conflicting events for display in the error message.
     */
    public List<Event> getConflictingEvents(LocalDate date, String venue,
                                             LocalTime startTime, LocalTime endTime,
                                             int excludeId) {
        String sql = """
            SELECT e.*, u.name as creator_name
            FROM events e
            LEFT JOIN users u ON e.created_by = u.id
            WHERE e.date = ?
              AND e.venue = ?
              AND e.id != ?
              AND e.status NOT IN ('REJECTED', 'DRAFT')
              AND (e.start_time < ? AND e.end_time > ?)
            """;
        return queryList(sql, ps -> {
            ps.setDate(1, Date.valueOf(date));
            ps.setString(2, venue);
            ps.setInt(3, excludeId);
            ps.setTime(4, Time.valueOf(endTime));
            ps.setTime(5, Time.valueOf(startTime));
        });
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    @FunctionalInterface
    interface PreparedStatementConsumer {
        void accept(PreparedStatement ps) throws SQLException;
    }

    private List<Event> queryList(String sql, PreparedStatementConsumer paramSetter) {
        List<Event> events = new ArrayList<>();
        try (PreparedStatement ps = getConn().prepareStatement(sql)) {
            paramSetter.accept(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error querying events: " + e.getMessage(), e);
        }
        return events;
    }

    private Event mapRow(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.setId(rs.getInt("id"));
        e.setTitle(rs.getString("title"));
        e.setDescription(rs.getString("description"));
        e.setDate(rs.getDate("date").toLocalDate());
        e.setStartTime(rs.getTime("start_time").toLocalTime());
        e.setEndTime(rs.getTime("end_time").toLocalTime());
        e.setVenue(rs.getString("venue"));
        e.setExpectedParticipants(rs.getInt("expected_participants"));
        BigDecimal budget = rs.getBigDecimal("budget");
        e.setBudget(budget != null ? budget : BigDecimal.ZERO);
        e.setEventType(EventType.valueOf(rs.getString("event_type")));
        e.setStatus(EventStatus.valueOf(rs.getString("status")));
        e.setCreatedBy(rs.getInt("created_by"));
        e.setCurrentStep(rs.getInt("current_step"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) e.setCreatedAt(ts.toLocalDateTime());
        // Joined field
        String creatorName = rs.getString("creator_name");
        e.setCreatedByName(creatorName);
        return e;
    }
}
