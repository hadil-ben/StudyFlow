package com.studyflow.repository;

import com.studyflow.model.Reminder;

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

/** Persists and retrieves reminders from the StudyFlow SQLite database. */
public class ReminderRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /** Inserts a reminder into the database. */
    public void saveReminder(Reminder reminder) throws SQLException {
        Objects.requireNonNull(reminder, "Reminder cannot be null.");
        String sql = "INSERT INTO reminders (id, message, trigger_time, triggered, cancelled) VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, reminder.getId().toString());
            statement.setString(2, reminder.getMessage());
            statement.setString(3, reminder.getTriggerTime().format(DATE_TIME_FORMATTER));
            statement.setInt(4, reminder.isTriggered() ? 1 : 0);
            statement.setInt(5, reminder.isCancelled() ? 1 : 0);
            statement.executeUpdate();
        }
    }

    /** Returns all reminders currently stored in the database. */
    public List<Reminder> getAllReminders() throws SQLException {
        String sql = "SELECT id, message, trigger_time, triggered, cancelled FROM reminders";
        List<Reminder> reminders = new ArrayList<>();

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                reminders.add(mapReminder(resultSet));
            }
        }
        return List.copyOf(reminders);
    }

    /** Returns the reminder with the given ID, or empty when it does not exist. */
    public Optional<Reminder> getReminderById(UUID id) throws SQLException {
        Objects.requireNonNull(id, "Reminder ID cannot be null.");
        String sql = "SELECT id, message, trigger_time, triggered, cancelled FROM reminders WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapReminder(resultSet)) : Optional.empty();
            }
        }
    }

    /** Updates a stored reminder, returning false if it does not exist. */
    public boolean updateReminder(Reminder reminder) throws SQLException {
        Objects.requireNonNull(reminder, "Reminder cannot be null.");
        String sql = "UPDATE reminders SET message = ?, trigger_time = ?, triggered = ?, cancelled = ? WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, reminder.getMessage());
            statement.setString(2, reminder.getTriggerTime().format(DATE_TIME_FORMATTER));
            statement.setInt(3, reminder.isTriggered() ? 1 : 0);
            statement.setInt(4, reminder.isCancelled() ? 1 : 0);
            statement.setString(5, reminder.getId().toString());
            return statement.executeUpdate() > 0;
        }
    }

    /** Deletes the reminder with the given ID, returning false if it does not exist. */
    public boolean deleteReminder(UUID id) throws SQLException {
        Objects.requireNonNull(id, "Reminder ID cannot be null.");
        String sql = "DELETE FROM reminders WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            return statement.executeUpdate() > 0;
        }
    }

    private Reminder mapReminder(ResultSet resultSet) throws SQLException {
        return new Reminder(
                UUID.fromString(resultSet.getString("id")),
                resultSet.getString("message"),
                LocalDateTime.parse(resultSet.getString("trigger_time"), DATE_TIME_FORMATTER),
                resultSet.getInt("triggered") != 0,
                resultSet.getInt("cancelled") != 0
        );
    }
}
