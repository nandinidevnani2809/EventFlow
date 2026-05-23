package com.eventflow;

import com.eventflow.dao.EventDAO;
import com.eventflow.model.Event;
import com.eventflow.service.AuthService;
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.FileOutputStream;
import java.net.URL;
import java.time.YearMonth;
import java.util.List;

/**
 * Main JavaFX Application entry point.
 *
 * Handles:
 *  - Application lifecycle (start, stop)
 *  - Screen navigation (switching between FXML views)
 *  - Global state (viewing/editing event references for navigation context)
 */
public class App extends Application {

    // ── Static navigation state ───────────────────────────────────────────────
    private static Stage    primaryStage;
    private static Event    viewingEvent;   // event to display in EventDetails
    private static Event    editingEvent;   // event to edit in EventCreation

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        stage.setTitle("Smart Event Approval Workflow System");
        stage.setMinWidth(1100);
        stage.setMinHeight(720);
        stage.setWidth(1280);
        stage.setHeight(800);

        // Navigate to Login on startup
        navigateTo("Login");
        stage.show();
    }

    @Override
    public void stop() {
        // Close DB connection on app shutdown
        try {
            com.eventflow.dao.DatabaseConnection.getInstance().closeConnection();
        } catch (Exception ignored) {}
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    /**
     * Navigates to a named screen by loading its FXML file.
     *
     * Supported names:
     *   "Login", "Dashboard", "EventCreation", "ApprovalPanel",
     *   "EventDetails", "Notifications", "MyEvents", "AllEvents"
     */
    public static void navigateTo(String screenName) {
        try {
            String fxmlPath = switch (screenName) {
                case "Login"          -> "/fxml/Login.fxml";
                case "Dashboard"      -> "/fxml/Dashboard.fxml";
                case "EventCreation"  -> "/fxml/EventCreation.fxml";
                case "ApprovalPanel"  -> "/fxml/ApprovalPanel.fxml";
                case "EventDetails"   -> "/fxml/EventDetails.fxml";
                case "Notifications"  -> "/fxml/Notifications.fxml";
                case "MyEvents"       -> "/fxml/MyEvents.fxml";
                case "AllEvents"      -> "/fxml/AllEvents.fxml";
                default               -> "/fxml/Dashboard.fxml";
            };

            URL resource = App.class.getResource(fxmlPath);
            if (resource == null) {
                // Fallback: navigate to dashboard if screen not yet implemented
                System.err.println("[App] FXML not found: " + fxmlPath + " → redirecting to Dashboard");
                if (!screenName.equals("Dashboard")) navigateTo("Dashboard");
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();

            Scene scene = primaryStage.getScene();
            if (scene == null) {
                scene = new Scene(root);
                primaryStage.setScene(scene);
            } else {
                scene.setRoot(root);
            }

        } catch (Exception e) {
            System.err.println("[App] Navigation error to " + screenName + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Navigates to the EventDetails screen for a specific event.
     */
    public static void navigateToEventDetails(Event event) {
        viewingEvent = event;
        navigateTo("EventDetails");
    }

    // ── Global state accessors ────────────────────────────────────────────────

    public static Event getViewingEvent()           { return viewingEvent; }
    public static void  clearViewingEvent()         { viewingEvent = null; }

    public static Event getEditingEvent()           { return editingEvent; }
    public static void  setEditingEvent(Event e)    { editingEvent = e; }
    public static void  clearEditingEvent()         { editingEvent = null; }

    public static Stage getPrimaryStage()           { return primaryStage; }

    // ── PDF Export ────────────────────────────────────────────────────────────

    /**
     * Exports the calendar for the given month to a PDF file.
     * Uses iText (lowagie) library.
     */
    public static void exportCalendarToPDF(YearMonth yearMonth) {
        try {
            EventDAO eventDAO = new EventDAO();
            List<Event> events = eventDAO.findByMonth(yearMonth.getYear(), yearMonth.getMonthValue());

            String filename = "EventCalendar_"
                + yearMonth.getYear() + "_"
                + String.format("%02d", yearMonth.getMonthValue()) + ".pdf";

            Document document = new Document();
            PdfWriter.getInstance(document, new FileOutputStream(filename));
            document.open();

            document.add(new Paragraph(
                "Event Calendar – " + yearMonth.getMonth().name() + " " + yearMonth.getYear()));
            document.add(new Paragraph("Generated by Smart Event Approval Workflow System\n\n"));

            if (events.isEmpty()) {
                document.add(new Paragraph("No events found for this month."));
            } else {
                for (Event e : events) {
                    document.add(new Paragraph(
                        e.getDate() + " | " + e.getStartTime() + "–" + e.getEndTime()
                        + " | " + e.getVenue() + "\n"
                        + e.getTitle() + " [" + e.getStatus().getDisplayName() + "]\n"
                        + "Organized by: " + (e.getCreatedByName() != null ? e.getCreatedByName() : "—")
                        + "\n—————————————————————\n"));
                }
            }

            document.close();

            // Show success alert
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.INFORMATION);
            alert.setTitle("PDF Exported");
            alert.setContentText("Calendar exported to: " + filename);
            alert.showAndWait();

        } catch (Exception e) {
            System.err.println("[App] PDF export error: " + e.getMessage());
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.ERROR);
            alert.setTitle("Export Error");
            alert.setContentText("Failed to export PDF: " + e.getMessage());
            alert.showAndWait();
        }
    }

    // ── Main ─────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        launch(args);
    }
}
