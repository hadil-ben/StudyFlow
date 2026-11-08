
package com.studyflow;

import javafx.application.Application;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import com.studyflow.controller.DashboardController;
import com.studyflow.patterns.observer.Publisher;
import com.studyflow.patterns.observer.DashboardListener;
import com.studyflow.service.ReminderService;
import com.studyflow.model.Reminder;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import com.studyflow.patterns.observer.DesktopNotificationListener;
public class MainApp extends Application {
    private ScheduledService<Void> reminderChecker;

    @Override
    public void start(Stage primaryStage) {

        // Main layout
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #F5F7FB;");

        // 1. Sidebar
        VBox sidebar = new VBox(25);
        sidebar.setPadding(new Insets(30, 20, 30, 20));
        sidebar.setPrefWidth(220);
        sidebar.setStyle("-fx-background-color: #17243A;");

        Label logo = new Label("StudyFlow");
        logo.setStyle(
                "-fx-font-size: 25px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;"
        );

        Label dashboardLink = createSidebarItem("Dashboard");
        Label subjectsLink = createSidebarItem("My Subjects");
        Label tasksLink = createSidebarItem("My Tasks");
        Label remindersLink = createSidebarItem("Reminders");
        Label sessionsLink = createSidebarItem("Study Sessions");

        sidebar.getChildren().addAll(
                logo,
                dashboardLink,
                subjectsLink,
                tasksLink,
                remindersLink,
                sessionsLink
        );

        // 2. Header
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(25, 35, 25, 35));
        header.setStyle("-fx-background-color: white;");

        Label pageTitle = new Label("Dashboard");
        pageTitle.setStyle(
                "-fx-font-size: 24px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #17243A;"
        );

        header.getChildren().add(pageTitle);

        // 3. Main content
        VBox content = new VBox(25);
        content.setPadding(new Insets(30));

        Label welcome = new Label("Welcome to StudyFlow!");
        welcome.setStyle(
                "-fx-font-size: 28px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #17243A;"
        );

        Label subtitle = new Label(
                "Stay organized. Make progress every day."
        );
        subtitle.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #718096;"
        );

        // Dashboard cards
        GridPane cards = new GridPane();
        cards.setHgap(20);
        cards.setVgap(20);

        VBox subjectsCard = createCard("My Subjects", "0");
        VBox tasksCard = createCard("My Tasks", "0");
        VBox remindersCard = createCard("Upcoming Reminders", "0");
        Label reminderCount = (Label) remindersCard.lookup("#reminder-count");

        cards.add(subjectsCard, 0, 0);
        cards.add(tasksCard, 1, 0);
        cards.add(remindersCard, 2, 0);

        // Upcoming reminders section
        Label remindersTitle = new Label("Upcoming Reminders");
        remindersTitle.setStyle(
                "-fx-font-size: 20px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #17243A;"
        );

        ListView<String> reminderList = new ListView<>();
        // Create the dashboard controller
        DashboardController dashboardController =
                new DashboardController(reminderList, reminderCount);

// Create the publisher
        Publisher publisher = new Publisher();

// Register the dashboard listener
        // Register the desktop notification listener
        publisher.subscribe(new DesktopNotificationListener());
        publisher.subscribe(
                new DashboardListener(dashboardController)
        );
        reminderList.setPlaceholder(
                new Label("No reminders yet. Your reminders will appear here.")
        );
        reminderList.setPrefHeight(200);

        // Add reminder form
        Label addReminderTitle = new Label("Add Reminder");
        addReminderTitle.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #17243A;");
        TextField messageField = new TextField();
        messageField.setPromptText("Reminder message");
        DatePicker datePicker = new DatePicker();
        datePicker.setPromptText("Reminder date");
        TextField timeField = new TextField();
        timeField.setPromptText("Time (HH:mm)");
        timeField.setPrefColumnCount(8);
        Button addReminderButton = new Button("Add Reminder");
        addReminderButton.setStyle("-fx-background-color: #3457D5; -fx-text-fill: white; -fx-font-weight: bold;");
        Label validationMessage = new Label();
        validationMessage.setStyle("-fx-text-fill: #C53030;");
        HBox reminderForm = new HBox(10, messageField, datePicker, timeField, addReminderButton);
        reminderForm.setAlignment(Pos.CENTER_LEFT);
        messageField.setPrefWidth(260);
        datePicker.setPrefWidth(160);
        HBox.setHgrow(messageField, Priority.ALWAYS);

        content.getChildren().addAll(
                welcome,
                subtitle,
                cards,
                addReminderTitle,
                reminderForm,
                validationMessage,
                remindersTitle,
                reminderList
        );

        VBox.setVgrow(reminderList, Priority.ALWAYS);

        // Create the reminder service
        ReminderService reminderService = new ReminderService(publisher);
        addReminderButton.setOnAction(event -> {
            String message = messageField.getText() == null ? "" : messageField.getText().trim();
            if (message.isEmpty()) {
                validationMessage.setText("Please enter a reminder message.");
                return;
            }
            if (datePicker.getValue() == null) {
                validationMessage.setText("Please select a reminder date.");
                return;
            }
            if (timeField.getText() == null || timeField.getText().trim().isEmpty()) {
                validationMessage.setText("Please enter a reminder time (HH:mm).");
                return;
            }

            LocalTime time;
            try {
                time = LocalTime.parse(timeField.getText().trim());
            } catch (DateTimeParseException exception) {
                validationMessage.setText("Enter a valid time in 24-hour HH:mm format.");
                return;
            }

            LocalDateTime triggerTime = LocalDateTime.of(datePicker.getValue(), time);
            Reminder reminder = new Reminder(message, triggerTime);
            try {
                reminderService.addReminder(reminder);
                dashboardController.displayScheduledReminder(reminder);
                validationMessage.setStyle("-fx-text-fill: #2F855A;");
                validationMessage.setText("Reminder added successfully.");
                messageField.clear();
                datePicker.setValue(null);
                timeField.clear();
            } catch (IllegalArgumentException exception) {
                validationMessage.setStyle("-fx-text-fill: #C53030;");
                validationMessage.setText("Could not add the reminder. Please try again.");
            }
        });

        // 4. Assemble the dashboard
        root.setLeft(sidebar);
        root.setTop(header);
        root.setCenter(content);

        // 5. Create the scene
        Scene scene = new Scene(root, 1100, 700);

        primaryStage.setTitle("StudyFlow - Dashboard");
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.setScene(scene);
        primaryStage.show();

        reminderChecker = new ScheduledService<>() {
            @Override
            protected Task<Void> createTask() {
                return new Task<>() {
                    @Override
                    protected Void call() {
                        reminderService.checkDueReminders();
                        return null;
                    }
                };
            }
        };
        reminderChecker.setPeriod(Duration.seconds(20));
        reminderChecker.setRestartOnFailure(true);
        reminderChecker.start();
    }

    @Override
    public void stop() {
        if (reminderChecker != null) {
            reminderChecker.cancel();
        }
    }

    private Label createSidebarItem(String text) {

        Label item = new Label(text);

        item.setStyle(
                "-fx-font-size: 15px;" +
                        "-fx-text-fill: #CBD5E1;" +
                        "-fx-cursor: hand;"
        );

        return item;
    }

    private VBox createCard(String title, String value) {

        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        card.setPrefWidth(220);
        card.setMinHeight(120);

        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #E5EAF1;" +
                        "-fx-border-radius: 12;"
        );

        Label titleLabel = new Label(title);
        titleLabel.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #718096;"
        );

        Label valueLabel = new Label(value);
        if ("Upcoming Reminders".equals(title)) {
            valueLabel.setId("reminder-count");
        }
        valueLabel.setStyle(
                "-fx-font-size: 30px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #17243A;"
        );

        card.getChildren().addAll(titleLabel, valueLabel);

        return card;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
