package com.studyflow.repository;

import com.studyflow.model.StudyFlowNotification;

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

/** Persists notification history in the existing StudyFlow SQLite database. */
public class NotificationRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public void saveNotification(StudyFlowNotification notification) throws SQLException {
        Objects.requireNonNull(notification, "Notification cannot be null.");
        String sql = "INSERT INTO notifications "
                + "(id, source_id, source_title, source, type, message, timestamp, read) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, notification.getId().toString());
            statement.setString(2, notification.getSourceId().toString());
            statement.setString(3, notification.getSourceTitle());
            statement.setString(4, notification.getSource().name());
            statement.setString(5, notification.getType().name());
            statement.setString(6, notification.getMessage());
            statement.setString(7, notification.getTimestamp().format(DATE_TIME_FORMATTER));
            statement.setInt(8, notification.isRead() ? 1 : 0);
            statement.executeUpdate();
        }
    }

    public List<StudyFlowNotification> getAllNotifications() throws SQLException {
        String sql = "SELECT id, source_id, source_title, source, type, message, timestamp, read "
                + "FROM notifications ORDER BY timestamp DESC, id DESC";
        List<StudyFlowNotification> notifications = new ArrayList<>();

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                notifications.add(mapNotification(resultSet));
            }
        }
        return List.copyOf(notifications);
    }

    public Optional<StudyFlowNotification> getNotificationById(UUID id) throws SQLException {
        Objects.requireNonNull(id, "Notification ID cannot be null.");
        String sql = "SELECT id, source_id, source_title, source, type, message, timestamp, read "
                + "FROM notifications WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapNotification(resultSet)) : Optional.empty();
            }
        }
    }

    public boolean hasNotificationForEvent(UUID sourceId, StudyFlowNotification.Source source,
                                           StudyFlowNotification.Type type) throws SQLException {
        Objects.requireNonNull(sourceId, "Notification source ID cannot be null.");
        Objects.requireNonNull(source, "Notification source cannot be null.");
        Objects.requireNonNull(type, "Notification type cannot be null.");
        String sql = "SELECT 1 FROM notifications WHERE source_id = ? AND source = ? AND type = ? LIMIT 1";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sourceId.toString());
            statement.setString(2, source.name());
            statement.setString(3, type.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean updateReadStatus(UUID id, boolean read) throws SQLException {
        Objects.requireNonNull(id, "Notification ID cannot be null.");
        String sql = "UPDATE notifications SET read = ? WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, read ? 1 : 0);
            statement.setString(2, id.toString());
            return statement.executeUpdate() > 0;
        }
    }

    public void markAllAsRead() throws SQLException {
        String sql = "UPDATE notifications SET read = 1 WHERE read = 0";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }

    public boolean deleteNotification(UUID id) throws SQLException {
        Objects.requireNonNull(id, "Notification ID cannot be null.");
        String sql = "DELETE FROM notifications WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id.toString());
            return statement.executeUpdate() > 0;
        }
    }

    private StudyFlowNotification mapNotification(ResultSet resultSet) throws SQLException {
        return new StudyFlowNotification(
                UUID.fromString(resultSet.getString("id")),
                UUID.fromString(resultSet.getString("source_id")),
                resultSet.getString("source_title"),
                StudyFlowNotification.Source.valueOf(resultSet.getString("source")),
                StudyFlowNotification.Type.valueOf(resultSet.getString("type")),
                resultSet.getString("message"),
                LocalDateTime.parse(resultSet.getString("timestamp"), DATE_TIME_FORMATTER),
                resultSet.getInt("read") != 0
        );
    }
}
