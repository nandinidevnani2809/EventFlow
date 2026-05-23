package com.eventflow.controller;

import com.eventflow.App;
import com.eventflow.dao.EventDAO;
import com.eventflow.model.Event;
import com.eventflow.model.EventStatus;
import com.eventflow.model.EventType;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Controller for "All Events" – shows all events in the system.
 * Accessible by all roles for visibility. Includes search and filter.
 */
public class AllEventsController implements Initializable {

    @FXML private TextField                      searchField;
    @FXML private ComboBox<String>               statusFilter;
    @FXML private ComboBox<String>               typeFilter;
    @FXML private TableView<Event>               eventsTable;
    @FXML private TableColumn<Event, String>     colTitle;
    @FXML private TableColumn<Event, String>     colDate;
    @FXML private TableColumn<Event, String>     colTime;
    @FXML private TableColumn<Event, String>     colVenue;
    @FXML private TableColumn<Event, String>     colType;
    @FXML private TableColumn<Event, String>     colStatus;
    @FXML private TableColumn<Event, String>     colCreator;
    @FXML private TableColumn<Event, String>     colBudget;
    @FXML private Label                          countLabel;

    private final EventDAO eventDAO = new EventDAO();
    private List<Event>    allEvents;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Initialize filters
        statusFilter.getItems().addAll(
            "All", "DRAFT", "PENDING_APPROVAL", "APPROVED", "REJECTED", "CHANGES_REQUESTED");
        statusFilter.setValue("All");
        typeFilter.getItems().addAll("All", "NORMAL", "HOSTEL", "LATE_NIGHT");
        typeFilter.setValue("All");

        // Configure columns
        colTitle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitle()));
        colDate.setCellValueFactory(d  -> new SimpleStringProperty(d.getValue().getDate().toString()));
        colTime.setCellValueFactory(d  -> new SimpleStringProperty(
            d.getValue().getStartTime() + " – " + d.getValue().getEndTime()));
        colVenue.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getVenue()));
        colType.setCellValueFactory(d  -> new SimpleStringProperty(d.getValue().getEventType().getDisplayName()));
        colStatus.setCellValueFactory(d-> new SimpleStringProperty(d.getValue().getStatus().getDisplayName()));
        colCreator.setCellValueFactory(d-> new SimpleStringProperty(
            d.getValue().getCreatedByName() != null ? d.getValue().getCreatedByName() : "—"));
        colBudget.setCellValueFactory(d -> new SimpleStringProperty(
            "₹" + d.getValue().getBudget().toPlainString()));

        // Color status column
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) {
                    setText(null);
                } else {
                    setText(s);
                    Event e = getTableRow().getItem();
                    if (e != null) {
                        setStyle("-fx-text-fill: " + getStatusColor(e.getStatus()) + "; -fx-font-weight: bold;");
                    }
                }
            }
        });

        // Double-click row → view details
        eventsTable.setRowFactory(tv -> {
            TableRow<Event> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    App.navigateToEventDetails(row.getItem());
                }
            });
            return row;
        });

        loadEvents();
    }

    private void loadEvents() {
        allEvents = eventDAO.findAll();
        eventsTable.getItems().setAll(allEvents);
        countLabel.setText(allEvents.size() + " events");
    }

    @FXML
    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();
        String type   = typeFilter.getValue();

        List<Event> filtered = allEvents.stream()
            .filter(e -> {
                boolean matchQ = query.isEmpty()
                    || e.getTitle().toLowerCase().contains(query)
                    || e.getVenue().toLowerCase().contains(query);
                boolean matchS = status.equals("All") || e.getStatus().name().equals(status);
                boolean matchT = type.equals("All")   || e.getEventType().name().equals(type);
                return matchQ && matchS && matchT;
            }).toList();

        eventsTable.getItems().setAll(filtered);
        countLabel.setText(filtered.size() + " events");
    }

    @FXML
    private void clearFilter() {
        searchField.clear();
        statusFilter.setValue("All");
        typeFilter.setValue("All");
        eventsTable.getItems().setAll(allEvents);
        countLabel.setText(allEvents.size() + " events");
    }

    @FXML
    private void goBack() { App.navigateTo("Dashboard"); }

    private String getStatusColor(EventStatus status) {
        return switch (status) {
            case APPROVED          -> "#4ade80";
            case PENDING_APPROVAL  -> "#fbbf24";
            case REJECTED          -> "#f87171";
            case CHANGES_REQUESTED -> "#60a5fa";
            default                -> "#94a3b8";
        };
    }
}
