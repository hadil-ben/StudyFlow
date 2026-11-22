package com.studyflow.repository;

import com.studyflow.model.Task;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Persists and retrieves tasks from the StudyFlow SQLite database. */
public class TaskRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /** Inserts a task into the database. */
    public void saveTask(Task task) throws SQLException {
        Objects.requireNonNull(task, "Task cannot be null.");
        String sql = "INSERT INTO tasks (id, title, description, due_date, status) VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, task.getId().toString());
            statement.setString(2, task.getTitle());
            statement.setString(3, task.getDescription());
            statement.setString(4, task.getDueDate().format(DATE_TIME_FORMATTER));
            statement.setString(5, task.getStatus().name());
            statement.executeUpdate();
        }
    }

    /** Returns all tasks currently stored in the database. */
    public List<Task> getAllTasks() throws SQLException {
        String sql = "SELECT id, title, description, due_date, status FROM tasks";
        List<Task> tasks = new ArrayList<>();

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tasks.add(mapTask(resultSet));
            }
        }
        return List.copyOf(tasks);
    }

    /** Returns the task with the given ID, or empty when no such task exists. */
    public Optional<Task> getTaskById(UUID id) throws SQLException {
        Objects.requireNonNull(id, "Task ID cannot be null.");
        String sql = "SELECT id, title, description, due_date, status FROM tasks WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapTask(resultSet)) : Optional.empty();
            }
        }
    }

    /** Updates the stored task, returning false if it does not exist. */
    public boolean updateTask(Task task) throws SQLException {
        Objects.requireNonNull(task, "Task cannot be null.");
        String sql = "UPDATE tasks SET title = ?, description = ?, due_date = ?, status = ? WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, task.getTitle());
            statement.setString(2, task.getDescription());
            statement.setString(3, task.getDueDate().format(DATE_TIME_FORMATTER));
            statement.setString(4, task.getStatus().name());
            statement.setString(5, task.getId().toString());
            return statement.executeUpdate() > 0;
        }
    }

    /** Deletes the task with the given ID, returning false if it does not exist. */
    public boolean deleteTask(UUID id) throws SQLException {
        Objects.requireNonNull(id, "Task ID cannot be null.");
        String sql = "DELETE FROM tasks WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            return statement.executeUpdate() > 0;
        }
    }

    private Task mapTask(ResultSet resultSet) throws SQLException {
        return new Task(
                UUID.fromString(resultSet.getString("id")),
                resultSet.getString("title"),
                resultSet.getString("description"),
                LocalDateTime.parse(resultSet.getString("due_date"), DATE_TIME_FORMATTER),
                Task.Status.valueOf(resultSet.getString("status"))
        );
    }
}
