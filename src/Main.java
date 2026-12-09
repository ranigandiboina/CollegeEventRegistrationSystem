import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class Main extends Application {
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path EVENTS_FILE = DATA_DIR.resolve("events.csv");
    private static final Path REG_FILE = DATA_DIR.resolve("registrations.csv");

    private final ObservableList<Event> events = FXCollections.observableArrayList();
    private final ObservableList<Registration> registrations = FXCollections.observableArrayList();
    private BorderPane root;
    private Label eventCountValue;
    private Label registrationCountValue;
    private Label upcomingCountValue;

    @Override
    public void start(Stage stage) {
        try {
            Files.createDirectories(DATA_DIR);
            loadData();
        } catch (IOException ex) {
            showError("Could not load saved data: " + ex.getMessage());
        }

        Label title = new Label("COLLEGE EVENT REGISTRATION SYSTEM");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");
        HBox header = new HBox(title);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(22));
        header.setStyle("-fx-background-color: #243B55;");

        Button dashboard = navButton("Dashboard");
        Button addEvent = navButton("Add Event");
        Button viewEvents = navButton("View Events");
        Button register = navButton("Student Registration");
        Button viewRegistrations = navButton("View Registrations");

        VBox sidebar = new VBox(14, dashboard, addEvent, viewEvents, register, viewRegistrations);
        sidebar.setPadding(new Insets(22, 15, 22, 15));
        sidebar.setPrefWidth(205);
        sidebar.setStyle("-fx-background-color: #E8EEF5;");

        root = new BorderPane();
        root.setTop(header);
        root.setLeft(sidebar);

        dashboard.setOnAction(e -> showDashboard());
        addEvent.setOnAction(e -> showAddEvent());
        viewEvents.setOnAction(e -> showEvents());
        register.setOnAction(e -> showRegistrationForm());
        viewRegistrations.setOnAction(e -> showRegistrations());

        showDashboard();
        stage.setTitle("College Event Registration System");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(new Scene(root, 1050, 680));
        stage.show();
    }

    private Button navButton(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setPrefHeight(42);
        b.setStyle("-fx-font-size: 13px; -fx-background-radius: 7; -fx-cursor: hand;");
        return b;
    }

    private void showDashboard() {
        Label heading = heading("Dashboard");
        eventCountValue = new Label();
        registrationCountValue = new Label();
        upcomingCountValue = new Label();

        HBox cards = new HBox(18,
                statCard("Total Events", eventCountValue),
                statCard("Total Registrations", registrationCountValue),
                statCard("Upcoming Events", upcomingCountValue));
        cards.setAlignment(Pos.CENTER);
        cards.setPadding(new Insets(20));

        Label welcome = new Label("Welcome to College Events!");
        welcome.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #243B55;");
        Label note = new Label("Create events, register students and manage registrations in one place.");
        note.setStyle("-fx-font-size: 14px; -fx-text-fill: #555555;");
        VBox page = new VBox(20, heading, cards, welcome, note);
        page.setAlignment(Pos.TOP_CENTER);
        page.setPadding(new Insets(30));
        refreshDashboardCounts();
        root.setCenter(page);
    }

    private VBox statCard(String name, Label value) {
        Label title = new Label(name);
        title.setStyle("-fx-font-size: 14px; -fx-text-fill: #526477;");
        value.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #243B55;");
        VBox card = new VBox(12, title, value);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(22));
        card.setPrefWidth(210);
        card.setStyle("-fx-background-color: white; -fx-border-color: #D5DEE8; -fx-border-radius: 10; -fx-background-radius: 10;");
        return card;
    }

    private void refreshDashboardCounts() {
        if (eventCountValue != null) eventCountValue.setText(String.valueOf(events.size()));
        if (registrationCountValue != null) registrationCountValue.setText(String.valueOf(registrations.size()));
        if (upcomingCountValue != null) {
            long count = events.stream().filter(e -> !e.date.isBefore(LocalDate.now())).count();
            upcomingCountValue.setText(String.valueOf(count));
        }
    }

    private void showAddEvent() {
        Label heading = heading("Add New Event");
        TextField name = new TextField();
        name.setPromptText("Enter event name");
        ComboBox<String> category = new ComboBox<>();
        category.getItems().addAll("Technical", "Cultural", "Sports", "Workshop", "Other");
        category.setPromptText("Select category");
        DatePicker date = new DatePicker(LocalDate.now());
        TextField venue = new TextField();
        venue.setPromptText("Enter venue");
        TextField capacity = new TextField();
        capacity.setPromptText("Enter maximum participants");

        Button save = primaryButton("Save Event");
        save.setOnAction(e -> {
            String eventName = name.getText().trim();
            String eventVenue = venue.getText().trim();
            if (eventName.isEmpty() || category.getValue() == null || date.getValue() == null
                    || eventVenue.isEmpty() || capacity.getText().trim().isEmpty()) {
                showWarning("Please fill in all event details.");
                return;
            }
            int max;
            try {
                max = Integer.parseInt(capacity.getText().trim());
                if (max <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                showWarning("Maximum participants must be a positive whole number.");
                return;
            }
            if (date.getValue().isBefore(LocalDate.now())) {
                showWarning("Event date cannot be in the past.");
                return;
            }
            Event event = new Event(UUID.randomUUID().toString(), eventName, category.getValue(),
                    date.getValue(), eventVenue, max);
            events.add(event);
            saveEvents();
            showInfo("Event added successfully.");
            name.clear();
            category.setValue(null);
            date.setValue(LocalDate.now());
            venue.clear();
            capacity.clear();
        });

        GridPane form = new GridPane();
        form.setHgap(15);
        form.setVgap(13);
        form.addRow(0, new Label("Event Name:"), name);
        form.addRow(1, new Label("Category:"), category);
        form.addRow(2, new Label("Event Date:"), date);
        form.addRow(3, new Label("Venue:"), venue);
        form.addRow(4, new Label("Maximum Participants:"), capacity);
        form.add(save, 1, 5);
        styleForm(form);
        VBox page = new VBox(22, heading, form);
        page.setPadding(new Insets(30));
        root.setCenter(page);
    }

    private void showEvents() {
        Label heading = heading("View Events");
        TextField search = new TextField();
        search.setPromptText("Search by event name or venue");
        ComboBox<String> filter = new ComboBox<>();
        filter.getItems().add("All Categories");
        filter.getItems().addAll("Technical", "Cultural", "Sports", "Workshop", "Other");
        filter.setValue("All Categories");
        HBox tools = new HBox(10, search, filter);
        tools.setAlignment(Pos.CENTER_LEFT);

        TableView<Event> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().addAll(
                eventColumn("Event Name", e -> e.name),
                eventColumn("Category", e -> e.category),
                eventColumn("Date", e -> e.date.toString()),
                eventColumn("Venue", e -> e.venue),
                eventColumn("Capacity", e -> e.capacity + ""),
                eventColumn("Registered", e -> registrationCount(e.id) + "")
        );
        Runnable refresh = () -> {
            String q = search.getText().trim().toLowerCase();
            String cat = filter.getValue();
            table.setItems(FXCollections.observableArrayList(events.stream()
                    .filter(ev -> q.isEmpty() || ev.name.toLowerCase().contains(q)
                            || ev.venue.toLowerCase().contains(q))
                    .filter(ev -> cat == null || cat.equals("All Categories") || ev.category.equals(cat))
                    .collect(Collectors.toList())));
        };
        search.textProperty().addListener((obs, old, val) -> refresh.run());
        filter.setOnAction(e -> refresh.run());
        refresh.run();

        Button delete = new Button("Delete Selected Event");
        delete.setOnAction(e -> {
            Event selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { showWarning("Select an event first."); return; }
            if (registrationCount(selected.id) > 0) {
                showWarning("This event has registrations. Cancel those registrations before deleting it.");
                return;
            }
            if (confirm("Delete event '" + selected.name + "'?")) {
                events.remove(selected);
                saveEvents();
                refresh.run();
                refreshDashboardCounts();
            }
        });

        VBox page = new VBox(18, heading, tools, table, delete);
        page.setPadding(new Insets(25));
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setCenter(page);
    }

    private void showRegistrationForm() {
        Label heading = heading("Student Registration");
        ComboBox<Event> eventChoice = new ComboBox<>();
        eventChoice.setItems(FXCollections.observableArrayList(events));
        eventChoice.setPromptText("Select an event");
        eventChoice.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Event item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.name + " (" + item.date + ")");
            }
        });
        eventChoice.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Event item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Select an event" : item.name + " (" + item.date + ")");
            }
        });

        TextField studentName = new TextField();
        studentName.setPromptText("Enter student name");
        TextField roll = new TextField();
        roll.setPromptText("Enter roll number");
        TextField email = new TextField();
        email.setPromptText("Enter email address");
        TextField department = new TextField();
        department.setPromptText("Enter department / class");

        Button submit = primaryButton("Register Student");
        submit.setOnAction(e -> {
            Event selected = eventChoice.getValue();
            String sName = studentName.getText().trim();
            String sRoll = roll.getText().trim();
            String sEmail = email.getText().trim();
            String sDept = department.getText().trim();
            if (selected == null || sName.isEmpty() || sRoll.isEmpty() || sEmail.isEmpty() || sDept.isEmpty()) {
                showWarning("Please complete all registration fields.");
                return;
            }
            if (!sEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                showWarning("Enter a valid email address.");
                return;
            }
            if (registrations.stream().anyMatch(r -> r.eventId.equals(selected.id) && r.roll.equalsIgnoreCase(sRoll))) {
                showWarning("This student is already registered for this event.");
                return;
            }
            if (registrationCount(selected.id) >= selected.capacity) {
                showWarning("This event has reached its participant capacity.");
                return;
            }
            registrations.add(new Registration(UUID.randomUUID().toString(), selected.id,
                    sName, sRoll, sEmail, sDept, LocalDate.now()));
            saveRegistrations();
            showInfo("Student registered successfully.");
            studentName.clear(); roll.clear(); email.clear(); department.clear();
            eventChoice.setValue(null);
            refreshDashboardCounts();
        });

        GridPane form = new GridPane();
        form.setHgap(15);
        form.setVgap(13);
        form.addRow(0, new Label("Event:"), eventChoice);
        form.addRow(1, new Label("Student Name:"), studentName);
        form.addRow(2, new Label("Roll Number:"), roll);
        form.addRow(3, new Label("Email:"), email);
        form.addRow(4, new Label("Department / Class:"), department);
        form.add(submit, 1, 5);
        styleForm(form);
        VBox page = new VBox(22, heading, form);
        page.setPadding(new Insets(30));
        root.setCenter(page);
    }

    private void showRegistrations() {
        Label heading = heading("View Registrations");
        TextField search = new TextField();
        search.setPromptText("Search by student name, roll number or event");
        TableView<Registration> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().addAll(
                regColumn("Student Name", r -> r.studentName),
                regColumn("Roll Number", r -> r.roll),
                regColumn("Event", r -> eventName(r.eventId)),
                regColumn("Email", r -> r.email),
                regColumn("Department / Class", r -> r.department),
                regColumn("Registered On", r -> r.registeredOn.toString())
        );
        Runnable refresh = () -> {
            String q = search.getText().trim().toLowerCase();
            table.setItems(FXCollections.observableArrayList(registrations.stream()
                    .filter(r -> r.studentName.toLowerCase().contains(q)
                            || r.roll.toLowerCase().contains(q)
                            || eventName(r.eventId).toLowerCase().contains(q))
                    .collect(Collectors.toList())));
        };
        search.textProperty().addListener((obs, old, val) -> refresh.run());
        refresh.run();

        Button cancel = new Button("Cancel Selected Registration");
        cancel.setOnAction(e -> {
            Registration selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { showWarning("Select a registration first."); return; }
            if (confirm("Cancel registration for " + selected.studentName + "?")) {
                registrations.remove(selected);
                saveRegistrations();
                refresh.run();
                refreshDashboardCounts();
            }
        });
        VBox page = new VBox(18, heading, search, table, cancel);
        page.setPadding(new Insets(25));
        VBox.setVgrow(table, Priority.ALWAYS);
        root.setCenter(page);
    }

    private TableColumn<Event, String> eventColumn(String title, java.util.function.Function<Event, String> getter) {
        TableColumn<Event, String> col = new TableColumn<>(title);
        col.setCellValueFactory(data -> new SimpleStringProperty(getter.apply(data.getValue())));
        return col;
    }

    private TableColumn<Registration, String> regColumn(String title, java.util.function.Function<Registration, String> getter) {
        TableColumn<Registration, String> col = new TableColumn<>(title);
        col.setCellValueFactory(data -> new SimpleStringProperty(getter.apply(data.getValue())));
        return col;
    }

    private int registrationCount(String eventId) {
        return (int) registrations.stream().filter(r -> r.eventId.equals(eventId)).count();
    }

    private String eventName(String eventId) {
        return events.stream().filter(e -> e.id.equals(eventId)).map(e -> e.name).findFirst().orElse("Deleted event");
    }

    private Label heading(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #243B55;");
        return label;
    }

    private Button primaryButton(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: #243B55; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9 18 9 18;");
        return b;
    }

    private void styleForm(GridPane form) {
        form.setPadding(new Insets(22));
        form.setMaxWidth(600);
        form.setStyle("-fx-background-color: #F7F9FC; -fx-background-radius: 10;");
        for (javafx.scene.Node node : form.getChildren()) {
            if (node instanceof Control control) {
                control.setPrefWidth(300);
            }
        }
    }

    private boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void loadData() throws IOException {
        events.clear();
        registrations.clear();
        if (Files.exists(EVENTS_FILE)) {
            try (BufferedReader reader = Files.newBufferedReader(EVENTS_FILE, StandardCharsets.UTF_8)) {
                String line;
                boolean first = true;
                while ((line = reader.readLine()) != null) {
                    if (first) { first = false; if (line.startsWith("id,")) continue; }
                    List<String> f = parseCsv(line);
                    if (f.size() >= 6) {
                        try {
                            events.add(new Event(f.get(0), f.get(1), f.get(2),
                                    LocalDate.parse(f.get(3)), f.get(4), Integer.parseInt(f.get(5))));
                        } catch (RuntimeException ignored) { }
                    }
                }
            }
        }
        if (Files.exists(REG_FILE)) {
            try (BufferedReader reader = Files.newBufferedReader(REG_FILE, StandardCharsets.UTF_8)) {
                String line;
                boolean first = true;
                while ((line = reader.readLine()) != null) {
                    if (first) { first = false; if (line.startsWith("id,")) continue; }
                    List<String> f = parseCsv(line);
                    if (f.size() >= 7) {
                        try {
                            registrations.add(new Registration(f.get(0), f.get(1), f.get(2),
                                    f.get(3), f.get(4), f.get(5), LocalDate.parse(f.get(6))));
                        } catch (RuntimeException ignored) { }
                    }
                }
            }
        }
    }

    private void saveEvents() {
        try (BufferedWriter writer = Files.newBufferedWriter(EVENTS_FILE, StandardCharsets.UTF_8)) {
            writer.write("id,name,category,date,venue,capacity");
            writer.newLine();
            for (Event e : events) {
                writeCsvRow(writer, e.id, e.name, e.category, e.date.toString(), e.venue, String.valueOf(e.capacity));
            }
        } catch (IOException ex) {
            showError("Could not save events: " + ex.getMessage());
        }
    }

    private void saveRegistrations() {
        try (BufferedWriter writer = Files.newBufferedWriter(REG_FILE, StandardCharsets.UTF_8)) {
            writer.write("id,eventId,studentName,roll,email,department,registeredOn");
            writer.newLine();
            for (Registration r : registrations) {
                writeCsvRow(writer, r.id, r.eventId, r.studentName, r.roll, r.email, r.department, r.registeredOn.toString());
            }
        } catch (IOException ex) {
            showError("Could not save registrations: " + ex.getMessage());
        }
    }

    private void writeCsvRow(BufferedWriter writer, String... values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) writer.write(",");
            String value = values[i] == null ? "" : values[i];
            writer.write("\"" + value.replace("\"", "\"\"") + "\"");
        }
        writer.newLine();
    }

    private List<String> parseCsv(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());
        return values;
    }

    @Override
    public void stop() {
        saveEvents();
        saveRegistrations();
    }

    private static class Event {
        final String id, name, category, venue;
        final LocalDate date;
        final int capacity;
        Event(String id, String name, String category, LocalDate date, String venue, int capacity) {
            this.id = id; this.name = name; this.category = category;
            this.date = date; this.venue = venue; this.capacity = capacity;
        }
        @Override public String toString() { return name + " (" + date + ")"; }
    }

    private static class Registration {
        final String id, eventId, studentName, roll, email, department;
        final LocalDate registeredOn;
        Registration(String id, String eventId, String studentName, String roll,
                     String email, String department, LocalDate registeredOn) {
            this.id = id; this.eventId = eventId; this.studentName = studentName;
            this.roll = roll; this.email = email; this.department = department;
            this.registeredOn = registeredOn;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
