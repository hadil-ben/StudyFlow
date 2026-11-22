package com.studyflow.controller;

import com.studyflow.model.Task;
import com.studyflow.service.StudyFlowFacade;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class TaskController {

    private static final DateTimeFormatter DUE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, HH:mm");

    private final StudyFlowFacade studyFlowFacade;
    private final Label taskCountLabel;
    private final ListView<Task> taskList = new ListView<>();
    private final TextField titleField = new TextField();
    private final TextField descriptionField = new TextField();
    private final DatePicker dueDatePicker = new DatePicker();
    private final TextField dueTimeField = new TextField();
    private final Label validationMessage = new Label();
    private final Timeline statusRefresh;
    private final VBox view;

    public TaskController(StudyFlowFacade studyFlowFacade, Label taskCountLabel) {
        this.studyFlowFacade = studyFlowFacade;
        this.taskCountLabel = taskCountLabel;
        this.view = createView();
        refreshTasks();
        statusRefresh = new Timeline(new KeyFrame(Duration.seconds(30), event -> refreshTasks()));
        statusRefresh.setCycleCount(Timeline.INDEFINITE);
        statusRefresh.play();
    }

    public VBox getView() {
        return view;
    }

    private VBox createView() {
        Label heading = new Label("My Tasks");
        heading.getStyleClass().add("section-title");

        titleField.setPromptText("Task title");
        titleField.getStyleClass().add("text-field");
        descriptionField.setPromptText("Description (optional)");
        descriptionField.getStyleClass().add("text-field");
        dueDatePicker.setPromptText("Deadline date");
        dueDatePicker.getStyleClass().add("date-picker");
        dueTimeField.setPromptText("Time (HH:mm)");
        dueTimeField.setPrefColumnCount(5);
        dueTimeField.getStyleClass().add("text-field");
        titleField.setPrefWidth(150);

        Button addButton = new Button("Add Task");
        addButton.getStyleClass().add("primary-button");
        addButton.setOnAction(event -> addTask());

        HBox titleRow = new HBox(8, titleField, dueDatePicker, dueTimeField);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleField, Priority.ALWAYS);
        dueDatePicker.setPrefWidth(130);

        HBox detailsRow = new HBox(8, descriptionField, addButton);
        detailsRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(descriptionField, Priority.ALWAYS);

        validationMessage.setStyle("-fx-font-size: 11px; -fx-text-fill: #C44545;");
        taskList.setPlaceholder(new Label("No tasks yet. Add a task to get started."));
        taskList.getStyleClass().add("task-list");
        taskList.setPrefHeight(190);
        taskList.setMinHeight(120);
        taskList.setFixedCellSize(56);
        taskList.setCellFactory(list -> new TaskCell());

        VBox section = new VBox(7, heading, titleRow, detailsRow, validationMessage, taskList);
        section.setPadding(new Insets(10));
        section.getStyleClass().add("section-card");
        VBox.setVgrow(taskList, Priority.ALWAYS);
        return section;
    }

    private void addTask() {
        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        if (title.isEmpty()) {
            showValidation("Please enter a task title.");
            return;
        }
        if (dueDatePicker.getValue() == null) {
            showValidation("Please select a task deadline date.");
            return;
        }
        LocalTime dueTime;
        try {
            dueTime = LocalTime.parse(dueTimeField.getText() == null ? "" : dueTimeField.getText().trim());
        } catch (DateTimeParseException exception) {
            showValidation("Enter a valid deadline time in 24-hour HH:mm format.");
            return;
        }

        Task task = new Task(title, descriptionField.getText(),
                LocalDateTime.of(dueDatePicker.getValue(), dueTime));
        try {
            studyFlowFacade.addTask(task);
        } catch (IllegalStateException exception) {
            showPersistenceFailure("Task could not be saved. Please try again.");
            return;
        }
        clearForm();
        validationMessage.setStyle("-fx-font-size: 11px; -fx-text-fill: #278151;");
        validationMessage.setText("Task added successfully.");
        refreshTasks();
    }

    private void showValidation(String message) {
        validationMessage.setStyle("-fx-text-fill: #C53030;");
        validationMessage.setText(message);
    }

    private void clearForm() {
        titleField.clear();
        descriptionField.clear();
        dueDatePicker.setValue(null);
        dueTimeField.clear();
    }

    private void refreshTasks() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::refreshTasks);
            return;
        }
        taskList.setItems(FXCollections.observableArrayList(studyFlowFacade.getAllTasks()));
        taskCountLabel.setText(Integer.toString(studyFlowFacade.getAllTasks().size()));
        taskList.refresh();
    }

    public void close() {
        statusRefresh.stop();
    }

    private final class TaskCell extends ListCell<Task> {
        @Override
        protected void updateItem(Task task, boolean empty) {
            super.updateItem(task, empty);
            if (empty || task == null) {
                setGraphic(null);
                setText(null);
                return;
            }

            Label title = new Label(task.getTitle());
            title.getStyleClass().add("task-title");
            title.setMaxWidth(105);
            title.setMinWidth(70);
            HBox.setHgrow(title, Priority.ALWAYS);
            Label deadline = new Label(DUE_FORMAT.format(task.getDueDate()));
            deadline.getStyleClass().add("task-deadline");
            Label status = new Label(task.getStatus() == Task.Status.COMPLETED
                    ? "Completed" : task.isOverdue() ? "Overdue" : "Pending");
            status.getStyleClass().add("status-badge");
            status.getStyleClass().add(task.getStatus() == Task.Status.COMPLETED
                    ? "status-completed" : task.isOverdue() ? "status-overdue" : "status-pending");

            Button completeButton = new Button("Complete");
            completeButton.getStyleClass().add("secondary-button");
            completeButton.setDisable(task.getStatus() == Task.Status.COMPLETED);
            completeButton.setOnAction(event -> {
                try {
                    studyFlowFacade.markTaskCompleted(task.getId());
                    refreshTasks();
                } catch (IllegalStateException exception) {
                    showPersistenceFailure("Task completion could not be saved. Please try again.");
                }
            });
            Button deleteButton = new Button("Delete");
            deleteButton.getStyleClass().add("danger-button");
            deleteButton.setOnAction(event -> {
                try {
                    studyFlowFacade.deleteTask(task.getId());
                    refreshTasks();
                } catch (IllegalStateException exception) {
                    showPersistenceFailure("Task could not be deleted. Please try again.");
                }
            });
            HBox actions = new HBox(5, completeButton, deleteButton);
            actions.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(8, title, deadline, status, actions);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(4, 6, 4, 6));
            row.getStyleClass().add("task-row");
            setText(null);
            setGraphic(row);
        }
    }

    private void showPersistenceFailure(String message) {
        validationMessage.setStyle("-fx-text-fill: #C53030;");
        validationMessage.setText(message);
    }
}
