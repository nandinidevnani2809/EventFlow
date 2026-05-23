package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.dao.EventDAO;
import com.eventflow.dao.NotificationDAO;
import com.eventflow.model.Event;
import com.eventflow.model.EventStatus;
import com.eventflow.model.User;
import com.eventflow.model.UserRole;
import com.eventflow.service.AuthService;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.net.URL;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Controller for the main Dashboard screen.
 *
 * Features:
 *  - Monthly calendar view with event chips color-coded by status
 *  - Navigation between months
 *  - Click on a day to see events for that date
 *  - Sidebar statistics (pending / approved / rejected counts)
 *  - Live clock in status bar
 *  - Notification badge with unread count
 *  - Navigation to all other screens
 */
public class DashboardController implements Initializable {

    // ── FXML fields ───────────────────────────────────────────────────────────
    @FXML private Label      userNameLabel;
    @FXML private Label      userRoleLabel;
    @FXML private Label      monthYearLabel;
    @FXML private GridPane   calendarGrid;
    @FXML private GridPane   calDayHeaders;
    @FXML private Label      statusBarLabel;
    @FXML private Label      clockLabel;
    @FXML private Button     notifButton;
    @FXML private Label      notifBadge;

    @FXML private Label      statPending;
    @FXML private Label      statApproved;
    @FXML private Label      statRejected;

    @FXML private Button     btnDashboard;
    @FXML private Button     btnMyEvents;
    @FXML private Button     btnNewEvent;
    @FXML private Button     btnApprovals;
    @FXML private Button     btnAllEvents;

    // ── State ─────────────────────────────────────────────────────────────────
    private YearMonth currentYearMonth;
    private final EventDAO       eventDAO       = new EventDAO();
    private final NotificationDAO notifDAO      = new NotificationDAO();
    private final AuthService    authService    = AuthService.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        currentYearMonth = YearMonth.now();
        User user = authService.getCurrentUser();

        // User info in navbar
        userNameLabel.setText(user.getName());
        userRoleLabel.setText(user.getRole().getDisplayName());

        // Role-based sidebar visibility
        adjustSidebarForRole(user);

        // Build calendar
        buildCalendar();

        // Load stats
        loadStats();

        // Load notification badge
        refreshNotifBadge();

        // Live clock
        startClock();

        setStatus("Welcome, " + user.getName() + "!");
    }

    // ── Calendar ──────────────────────────────────────────────────────────────

    /** Builds the calendar grid for the current YearMonth. */
    private void buildCalendar() {
        calendarGrid.getChildren().clear();
        calendarGrid.getRowConstraints().clear();

        monthYearLabel.setText(
            currentYearMonth.getMonth().getDisplayName(
                java.time.format.TextStyle.FULL, Locale.ENGLISH)
            + " " + currentYearMonth.getYear());

        // Fetch events for this month
        List<Event> events = eventDAO.findByMonth(
            currentYearMonth.getYear(), currentYearMonth.getMonthValue());

        // Group events by date
        Map<LocalDate, List<Event>> eventsByDate = new HashMap<>();
        for (Event e : events) {
            eventsByDate.computeIfAbsent(e.getDate(), k -> new ArrayList<>()).add(e);
        }

        LocalDate firstDay = currentYearMonth.atDay(1);
        int startDow = firstDay.getDayOfWeek().getValue() % 7; // 0=Sun
        int daysInMonth = currentYearMonth.lengthOfMonth();
        LocalDate today = LocalDate.now();

        int row = 0;
        int col = startDow;
        int numRows = (int) Math.ceil((startDow + daysInMonth) / 7.0) + 1;

        // Add row constraints
        for (int r = 0; r < numRows; r++) {
            RowConstraints rc = new RowConstraints();
            rc.setVgrow(Priority.ALWAYS);
            rc.setMinHeight(90);
            calendarGrid.getRowConstraints().add(rc);
        }

        // Previous month filler days
        YearMonth prevMonth = currentYearMonth.minusMonths(1);
        int prevDays = prevMonth.lengthOfMonth();
        for (int d = startDow - 1; d >= 0; d--) {
            VBox cell = createDayCell(prevMonth.atDay(prevDays - d), true, null, today);
            calendarGrid.add(cell, startDow - 1 - d, row);
        }

        // Current month days
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate cellDate = currentYearMonth.atDay(day);
            List<Event> dayEvents = eventsByDate.getOrDefault(cellDate, Collections.emptyList());
            VBox cell = createDayCell(cellDate, false, dayEvents, today);
            calendarGrid.add(cell, col, row);
            col++;
            if (col == 7) { col = 0; row++; }
        }

        // Next month filler
        while (col < 7 && col > 0) {
            LocalDate nextDate = currentYearMonth.plusMonths(1).atDay(col - (7 - startDow - daysInMonth % 7) % 7);
            VBox cell = createDayCell(nextDate, true, null, today);
            calendarGrid.add(cell, col, row);
            col++;
        }
    }

    /** Creates a single calendar day cell with event chips. */
    private VBox createDayCell(LocalDate date, boolean otherMonth,
                                List<Event> events, LocalDate today) {
        VBox cell = new VBox(4);
        cell.setPadding(new Insets(2));
        cell.getStyleClass().add("cal-cell");

        if (otherMonth) {
            cell.getStyleClass().add("cal-cell-other-month");
        } else if (date.equals(today)) {
            cell.getStyleClass().add("cal-cell-today");
        }

        // Date number label
        Label dayLabel = new Label(String.valueOf(date.getDayOfMonth()));
        if (date.equals(today) && !otherMonth) {
            dayLabel.getStyleClass().add("cal-date-label-today");
        } else {
            dayLabel.getStyleClass().add("cal-date-label");
        }
        cell.getChildren().add(dayLabel);

        // Event chips (up to 3 shown, then "+N more")
        if (events != null && !events.isEmpty()) {
            int shown = Math.min(events.size(), 3);
            for (int i = 0; i < shown; i++) {
                Event ev = events.get(i);
                Label chip = new Label(truncate(ev.getTitle(), 18));
                chip.getStyleClass().addAll("cal-event-chip", getChipStyle(ev.getStatus()));
                chip.setTooltip(new Tooltip(ev.getTitle()
                    + " | " + ev.getStartTime() + " – " + ev.getEndTime()
                    + " | " + ev.getVenue()));
                chip.setMaxWidth(Double.MAX_VALUE);

                final Event clickedEvent = ev;
                chip.setOnMouseClicked(e -> App.navigateToEventDetails(clickedEvent));
                cell.getChildren().add(chip);
            }
            if (events.size() > 3) {
                Label more = new Label("+" + (events.size() - 3) + " more");
                more.getStyleClass().add("hint-text");
                cell.getChildren().add(more);
            }
        }

        // Click on empty area → show day events dialog
        List<Event> dayEventsFinal = events;
        cell.setOnMouseClicked(e -> {
            if (!otherMonth && dayEventsFinal != null && !dayEventsFinal.isEmpty()) {
                showDayEventsDialog(date, dayEventsFinal);
            }
        });
        cell.setCursor(Cursor.HAND);

        return cell;
    }

    /** Shows a popup dialog listing all events for a clicked day. */
    private void showDayEventsDialog(LocalDate date, List<Event> events) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Events on " + date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setStyle("-fx-background-color: #1a1d27;");

        for (Event e : events) {
            VBox card = new VBox(4);
            card.setStyle(
                "-fx-background-color: #252836; -fx-background-radius: 8px;"
                + "-fx-border-color: #3d4058; -fx-border-radius: 8px; -fx-border-width: 1px;"
                + "-fx-padding: 12px;");

            Label title = new Label(e.getTitle());
            title.setStyle("-fx-font-weight: bold; -fx-text-fill: #e2e8f0; -fx-font-size: 14px;");

            Label meta = new Label(e.getStartTime() + " – " + e.getEndTime()
                + " | " + e.getVenue());
            meta.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px;");

            Label status = new Label(e.getStatus().getDisplayName());
            status.setStyle("-fx-font-size: 11px; -fx-text-fill: " + getStatusColor(e.getStatus()) + ";");

            Button viewBtn = new Button("View Details →");
            viewBtn.getStyleClass().add("btn-outline-sm");
            final Event ev = e;
            viewBtn.setOnAction(a -> {
                dialog.close();
                App.navigateToEventDetails(ev);
            });

            card.getChildren().addAll(title, meta, status, viewBtn);
            content.getChildren().add(card);
        }

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getStylesheets().add(
            getClass().getResource("/css/styles.css").toExternalForm());
        dialog.showAndWait();
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    @FXML private void prevMonth() {
        currentYearMonth = currentYearMonth.minusMonths(1);
        buildCalendar();
    }

    @FXML private void nextMonth() {
        currentYearMonth = currentYearMonth.plusMonths(1);
        buildCalendar();
    }

    @FXML private void showCalendar()   { buildCalendar(); highlightNav(btnDashboard); }
    @FXML private void showMyEvents()   { App.navigateTo("MyEvents");    highlightNav(btnMyEvents); }
    @FXML private void showNewEvent()   { App.navigateTo("EventCreation"); highlightNav(btnNewEvent); }
    @FXML private void showApprovals()  { App.navigateTo("ApprovalPanel"); highlightNav(btnApprovals); }
    @FXML private void showAllEvents()  { App.navigateTo("AllEvents");   highlightNav(btnAllEvents); }

    @FXML private void handleLogout() {
        authService.logout();
        App.navigateTo("Login");
    }

    @FXML private void showNotifications() {
        App.navigateTo("Notifications");
    }

    @FXML private void exportPDF() {
        App.exportCalendarToPDF(currentYearMonth);
    }

    // ── Stats & Notifications ─────────────────────────────────────────────────

    private void loadStats() {
        List<Event> all = eventDAO.findAll();
        long pending   = all.stream().filter(e -> e.getStatus() == EventStatus.PENDING_APPROVAL).count();
        long approved  = all.stream().filter(e -> e.getStatus() == EventStatus.APPROVED).count();
        long rejected  = all.stream().filter(e -> e.getStatus() == EventStatus.REJECTED).count();
        statPending.setText(String.valueOf(pending));
        statApproved.setText(String.valueOf(approved));
        statRejected.setText(String.valueOf(rejected));
    }

    private void refreshNotifBadge() {
        User user = authService.getCurrentUser();
        int unread = notifDAO.countUnread(user.getId());
        if (unread > 0) {
            notifBadge.setText(String.valueOf(unread));
            notifBadge.setVisible(true);
        } else {
            notifBadge.setVisible(false);
        }
    }

    // ── Sidebar role control ──────────────────────────────────────────────────

    private void adjustSidebarForRole(User user) {
        boolean isClubHead = user.getRole() == UserRole.CLUB_HEAD;
        btnNewEvent.setManaged(isClubHead);
        btnNewEvent.setVisible(isClubHead);
        btnMyEvents.setManaged(isClubHead);
        btnMyEvents.setVisible(isClubHead);
        boolean isApprover = user.getRole() != UserRole.CLUB_HEAD;
        btnApprovals.setManaged(isApprover);
        btnApprovals.setVisible(isApprover);
    }

    // ── Clock ─────────────────────────────────────────────────────────────────

    private void startClock() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE, MMM d  HH:mm:ss");
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e ->
            clockLabel.setText(LocalDateTime.now().format(fmt))));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
        clockLabel.setText(LocalDateTime.now().format(fmt));
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void highlightNav(Button active) {
        for (Button b : List.of(btnDashboard, btnMyEvents, btnNewEvent, btnApprovals, btnAllEvents)) {
            b.getStyleClass().removeAll("sidebar-btn-active");
            if (!b.getStyleClass().contains("sidebar-btn")) b.getStyleClass().add("sidebar-btn");
        }
        active.getStyleClass().add("sidebar-btn-active");
    }

    private void setStatus(String msg) {
        statusBarLabel.setText(msg);
    }

    private String getChipStyle(EventStatus status) {
        return switch (status) {
            case APPROVED          -> "chip-approved";
            case PENDING_APPROVAL  -> "chip-pending";
            case REJECTED          -> "chip-rejected";
            case CHANGES_REQUESTED -> "chip-changes";
            default                -> "chip-draft";
        };
    }

    private String getStatusColor(EventStatus status) {
        return switch (status) {
            case APPROVED          -> "#4ade80";
            case PENDING_APPROVAL  -> "#fbbf24";
            case REJECTED          -> "#f87171";
            case CHANGES_REQUESTED -> "#60a5fa";
            default                -> "#94a3b8";
        };
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }
}
