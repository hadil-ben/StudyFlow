
package com.studyflow;

import javafx.application.Application;
import javafx.concurrent.ScheduledService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import com.studyflow.controller.DashboardController;
import com.studyflow.controller.TaskController;
import com.studyflow.controller.NotificationCenterController;
import com.studyflow.service.ReminderService;
import com.studyflow.service.TaskService;
import com.studyflow.service.StudyFlowFacade;
import com.studyflow.repository.DatabaseManager;
import com.studyflow.repository.ReminderRepository;
import com.studyflow.repository.TaskRepository;
import com.studyflow.repository.NotificationRepository;
import com.studyflow.service.NotificationService;
import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;
import com.studyflow.patterns.strategy.GroupedNotificationStrategy;
import com.studyflow.patterns.strategy.NormalNotificationStrategy;
import com.studyflow.patterns.strategy.NotificationManager;
import com.studyflow.patterns.strategy.NotificationPriority;
import com.studyflow.patterns.strategy.NotificationStrategy;
import com.studyflow.patterns.strategy.PopupNotificationStrategy;
import com.studyflow.patterns.strategy.RepeatedNotificationStrategy;
import com.studyflow.patterns.strategy.ScheduledNotificationStrategy;
import com.studyflow.patterns.strategy.SilentNotificationStrategy;
import javafx.scene.control.ComboBox;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.sql.SQLException;
import com.studyflow.patterns.factory.TaskNotificationCreator;
import com.studyflow.patterns.factory.ReminderNotificationCreator;
public class MainApp extends Application {
    private ScheduledService<Void> reminderChecker;
    private DashboardController dashboardController;
    private TaskController taskController;
    private NotificationCenterController notificationCenterController;
    private NotificationManager notificationManager;

    @Override
    public void start(Stage primaryStage) {

        // Strategy pattern: the manager delegates delivery to the current NotificationStrategy.
        notificationCenterController = new NotificationCenterController();
        notificationManager = new NotificationManager(new NormalNotificationStrategy(),
                notificationCenterController);
        TaskService taskService;
        ReminderService reminderService;
        NotificationService notificationService;
        try {
            DatabaseManager.initializeDatabase();
            notificationService = new NotificationService(new NotificationRepository());
            taskService = new TaskService(notificationManager, new TaskNotificationCreator(),
                    new TaskRepository(), notificationService);
            reminderService = new ReminderService(notificationManager, new ReminderNotificationCreator(),
                    new ReminderRepository(), notificationService);
        } catch (SQLException | IllegalStateException exception) {
            System.err.println("Could not initialize the StudyFlow database or load saved tasks, reminders, and notifications.");
            exception.printStackTrace(System.err);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Startup Failed");
            alert.setHeaderText("StudyFlow could not start");
            alert.setContentText("The database could not be initialized or saved tasks, reminders, and notifications could not be loaded. See the console for details.");
            alert.showAndWait();
            notificationManager.close();
            javafx.application.Platform.exit();
            return;
        }
        StudyFlowFacade studyFlowFacade = new StudyFlowFacade(taskService, reminderService, notificationService);
        notificationCenterController.setFacade(studyFlowFacade);
        notificationCenterController.restoreHistory(studyFlowFacade.getAllNotifications());

        // Main layout
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        // 1. Sidebar
        VBox sidebar = new VBox(9);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);

        Label logo = new Label("StudyFlow");
        logo.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: white; -fx-padding: 0 0 20 6;");

        Label navCaption = new Label("WORKSPACE");
        navCaption.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #8090A8; -fx-padding: 4 0 5 10;");
        HBox dashboardLink = createSidebarItem("\u2302", "Dashboard", true);
        HBox subjectsLink = createSidebarItem("\u25A4", "My Subjects", false);
        HBox tasksLink = createSidebarItem("\u2713", "My Tasks", false);
        HBox remindersLink = createSidebarItem("\u25F7", "Reminders", false);
        HBox sessionsLink = createSidebarItem("\u25C9", "Study Sessions", false);

        sidebar.getChildren().addAll(
                logo,
                navCaption,
                dashboardLink,
                subjectsLink,
                tasksLink,
                remindersLink,
                sessionsLink
        );

        // 2. Header
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("dashboard-header");

        Label pageTitle = new Label("Dashboard");
        pageTitle.setStyle("-fx-font-size: 21px; -fx-font-weight: bold; -fx-text-fill: #17243A;");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        header.setSpacing(8);
        header.getChildren().addAll(pageTitle, headerSpacer, createStrategyControls(),
                notificationCenterController.getBellNode());

        // 3. Main content
        VBox content = new VBox(13);
        content.getStyleClass().add("dashboard-content");

        Label eyebrow = new Label("YOUR STUDY SPACE");
        eyebrow.getStyleClass().add("eyebrow");
        Label welcome = new Label("Welcome back to StudyFlow");
        welcome.getStyleClass().add("welcome-title");

        Label subtitle = new Label(
                "Stay organized. Make progress every day."
        );
        subtitle.getStyleClass().add("welcome-subtitle");
        VBox welcomeBlock = new VBox(3, eyebrow, welcome, subtitle);

        // Dashboard cards
        GridPane cards = new GridPane();
        cards.setHgap(14);
        cards.setVgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            cards.getColumnConstraints().add(column);
        }
        cards.setMaxWidth(Double.MAX_VALUE);

        VBox subjectsCard = createCard("My Subjects", "0", "\u25A4");
        VBox tasksCard = createCard("My Tasks", "0", "\u2713");
        VBox remindersCard = createCard("Upcoming Reminders", "0", "\u25F7");
        Label reminderCount = (Label) remindersCard.lookup("#reminder-count");
        Label taskCount = (Label) tasksCard.lookup("#task-count");
        taskController = new TaskController(studyFlowFacade, taskCount);

        cards.add(subjectsCard, 0, 0);
        cards.add(tasksCard, 1, 0);
        cards.add(remindersCard, 2, 0);

        // Upcoming reminders section
        Label remindersTitle = new Label("Upcoming Reminders");
        remindersTitle.getStyleClass().add("section-title");

        ListView<String> reminderList = new ListView<>();
        // Create the dashboard controller
        dashboardController = new DashboardController(reminderList, reminderCount);

        LocalDateTime now = LocalDateTime.now();
        for (Reminder reminder : studyFlowFacade.getAllReminders()) {
            if (reminder.getTriggerTime().isAfter(now)
                    && !reminder.isTriggered()
                    && !reminder.isCancelled()) {
                dashboardController.displayScheduledReminder(reminder);
            }
        }

        reminderList.setPlaceholder(
                new Label("No reminders yet. Your reminders will appear here.")
        );
        reminderList.getStyleClass().add("reminder-list");
        reminderList.setPrefHeight(190);
        reminderList.setMinHeight(120);

        // Add reminder form
        TextField messageField = new TextField();
        messageField.setPromptText("Reminder message");
        messageField.getStyleClass().add("text-field");
        DatePicker datePicker = new DatePicker();
        datePicker.setPromptText("Reminder date");
        datePicker.getStyleClass().add("date-picker");
        TextField timeField = new TextField();
        timeField.setPromptText("Time (HH:mm)");
        timeField.setPrefColumnCount(4);
        timeField.getStyleClass().add("text-field");
        Button addReminderButton = new Button("Add Reminder");
        addReminderButton.getStyleClass().add("primary-button");
        Label validationMessage = new Label();
        validationMessage.setStyle("-fx-font-size: 11px; -fx-text-fill: #C44545;");
        HBox reminderForm = new HBox(10, messageField, datePicker, timeField, addReminderButton);
        reminderForm.setAlignment(Pos.CENTER_LEFT);
        reminderForm.setSpacing(6);
        messageField.setPrefWidth(105);
        messageField.setMinWidth(70);
        datePicker.setPrefWidth(110);
        HBox.setHgrow(messageField, Priority.ALWAYS);

        VBox remindersPanel = new VBox(8, remindersTitle, reminderForm, validationMessage, reminderList);
        remindersPanel.setPadding(new Insets(10));
        remindersPanel.getStyleClass().add("section-card");
        VBox.setVgrow(reminderList, Priority.ALWAYS);

        HBox dashboardColumns = new HBox(14, taskController.getView(), remindersPanel);
        HBox.setHgrow(taskController.getView(), Priority.ALWAYS);
        HBox.setHgrow(remindersPanel, Priority.ALWAYS);
        dashboardColumns.setMinHeight(0);
        VBox.setVgrow(dashboardColumns, Priority.ALWAYS);
        content.getChildren().addAll(welcomeBlock, cards, dashboardColumns);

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
                studyFlowFacade.addReminder(reminder);
                dashboardController.displayScheduledReminder(reminder);
                validationMessage.setStyle("-fx-text-fill: #2F855A;");
                validationMessage.setText("Reminder added successfully.");
                messageField.clear();
                datePicker.setValue(null);
                timeField.clear();
            } catch (IllegalArgumentException | IllegalStateException exception) {
                validationMessage.setStyle("-fx-text-fill: #C53030;");
                validationMessage.setText("Could not add the reminder. Please try again.");
            }
        });

        // 4. Assemble the dashboard
        root.setLeft(sidebar);
        root.setTop(header);
        root.setCenter(content);

        // 5. Create the scene
        Scene scene = new Scene(root, 1280, 740);
        scene.getStylesheets().add(getClass().getResource("/com/studyflow/studyflow.css").toExternalForm());

        primaryStage.setTitle("StudyFlow - Dashboard");
        primaryStage.setMinWidth(1050);
        primaryStage.setMinHeight(680);
        primaryStage.setScene(scene);
        primaryStage.show();

        reminderChecker = new ScheduledService<>() {
            @Override
            protected javafx.concurrent.Task<Void> createTask() {
                return new javafx.concurrent.Task<>() {
                    @Override
                    protected Void call() {
                        // Pull model: the dashboard row is updated for each reminder just triggered.
                        for (Reminder dueReminder : studyFlowFacade.checkDueReminders()) {
                            dashboardController.displayReminder(dueReminder);
                        }
                        studyFlowFacade.checkTaskNotifications();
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
        if (taskController != null) {
            taskController.close();
        }
        if (notificationManager != null) {
            notificationManager.close();
        }
        if (notificationCenterController != null) {
            notificationCenterController.close();
        }
    }

    /** Lets the user switch the notification strategy at runtime and try each priority. */
    private HBox createStrategyControls() {
        Map<String, Supplier<NotificationStrategy>> strategies = new LinkedHashMap<>();
        strategies.put("Normal", NormalNotificationStrategy::new);
        strategies.put("Silent", SilentNotificationStrategy::new);
        strategies.put("Popup", PopupNotificationStrategy::new);
        strategies.put("Repeated", RepeatedNotificationStrategy::new);
        strategies.put("Grouped", GroupedNotificationStrategy::new);
        strategies.put("Scheduled (+10 s)",
                () -> ScheduledNotificationStrategy.after(java.time.Duration.ofSeconds(10)));

        ComboBox<String> strategyBox = new ComboBox<>();
        strategyBox.getItems().addAll(strategies.keySet());
        strategyBox.setValue("Normal");
        strategyBox.setOnAction(event ->
                notificationManager.setStrategy(strategies.get(strategyBox.getValue()).get()));

        ComboBox<NotificationPriority> priorityBox = new ComboBox<>();
        priorityBox.getItems().addAll(NotificationPriority.values());
        priorityBox.setValue(NotificationPriority.NORMAL);

        Button testButton = new Button("Test alert");
        testButton.getStyleClass().add("primary-button");
        testButton.setOnAction(event -> {
            NotificationPriority priority = priorityBox.getValue();
            StudyFlowNotification test = new StudyFlowNotification(UUID.randomUUID(), "Test alert",
                    StudyFlowNotification.Source.TASK, StudyFlowNotification.Type.UPCOMING_DEADLINE,
                    "Test notification with " + priority + " priority.", LocalDateTime.now());
            notificationManager.sendNotification(test, priority);
        });

        HBox controls = new HBox(6, new Label("Alerts:"), strategyBox, priorityBox, testButton);
        controls.setAlignment(Pos.CENTER_RIGHT);
        return controls;
    }

    private HBox createSidebarItem(String iconText, String text, boolean selected) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("sidebar-icon");
        Label title = new Label(text);
        HBox item = new HBox(12, icon, title);
        item.getStyleClass().add("sidebar-item");
        if (selected) {
            item.getStyleClass().add("sidebar-item-selected");
        }
        return item;
    }

    private VBox createCard(String title, String value, String iconText) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-card-title");
        Label icon = new Label(iconText);
        icon.getStyleClass().add("stat-card-icon");
        HBox cardHeading = new HBox(8, icon, titleLabel);
        cardHeading.setAlignment(Pos.CENTER_LEFT);
        Label valueLabel = new Label(value);
        if ("Upcoming Reminders".equals(title)) {
            valueLabel.setId("reminder-count");
        } else if ("My Tasks".equals(title)) {
            valueLabel.setId("task-count");
        }
        valueLabel.getStyleClass().add("stat-card-value");
        VBox card = new VBox(5, cardHeading, valueLabel);
        card.getStyleClass().add("stat-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(78);
        return card;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
