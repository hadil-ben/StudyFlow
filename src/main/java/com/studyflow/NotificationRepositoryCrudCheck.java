package com.studyflow;

import com.studyflow.model.StudyFlowNotification;
import com.studyflow.repository.DatabaseManager;
import com.studyflow.repository.NotificationRepository;

import java.time.LocalDateTime;
import java.util.UUID;

/** Temporary standalone CRUD check for NotificationRepository. */
public final class NotificationRepositoryCrudCheck {

    private NotificationRepositoryCrudCheck() {
    }

    public static void main(String[] args) throws Exception {
        DatabaseManager.initializeDatabase();
        NotificationRepository repository = new NotificationRepository();
        UUID notificationId = UUID.randomUUID();
        StudyFlowNotification notification = new StudyFlowNotification(
                notificationId,
                UUID.randomUUID(),
                "CRUD Check Task",
                StudyFlowNotification.Source.TASK,
                StudyFlowNotification.Type.OVERDUE,
                "Temporary notification repository check.",
                LocalDateTime.now().withNano(0),
                false
        );

        try {
            repository.saveNotification(notification);
            StudyFlowNotification saved = repository.getNotificationById(notificationId)
                    .orElseThrow(() -> new AssertionError("SAVE/READ BY ID failed: notification not found."));
            verifySame(notification, saved);
            success("SAVE and READ BY ID preserved UUID, all fields, and unread state.");

            StudyFlowNotification fromHistory = repository.getAllNotifications().stream()
                    .filter(item -> item.getId().equals(notificationId))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("READ ALL failed: notification not found."));
            verifySame(notification, fromHistory);
            success("READ ALL returned the notification with its original UUID and state.");

            if (!repository.updateReadStatus(notificationId, true)) {
                throw new AssertionError("UPDATE failed: repository reported no notification updated.");
            }
            StudyFlowNotification read = repository.getNotificationById(notificationId)
                    .orElseThrow(() -> new AssertionError("UPDATE failed: notification disappeared."));
            if (!read.isRead()) {
                throw new AssertionError("UPDATE failed: read status was not persisted.");
            }
            if (!repository.updateReadStatus(notificationId, false)) {
                throw new AssertionError("UPDATE failed: repository reported no notification updated to unread.");
            }
            read = repository.getNotificationById(notificationId)
                    .orElseThrow(() -> new AssertionError("UPDATE failed: notification disappeared."));
            if (read.isRead()) {
                throw new AssertionError("UPDATE failed: unread status was not persisted.");
            }
            success("UPDATE READ STATUS persisted both read and unread values.");

            if (!repository.deleteNotification(notificationId)) {
                throw new AssertionError("DELETE failed: repository reported no notification deleted.");
            }
            if (repository.getNotificationById(notificationId).isPresent()) {
                throw new AssertionError("DELETE failed: notification remains in the database.");
            }
            success("DELETE removed the notification.");
        } catch (Exception | AssertionError failure) {
            System.err.println("FAILURE: " + failure.getMessage());
            throw failure;
        } finally {
            repository.deleteNotification(notificationId);
        }
    }

    private static void verifySame(StudyFlowNotification expected, StudyFlowNotification actual) {
        if (!expected.getId().equals(actual.getId())
                || !expected.getSourceId().equals(actual.getSourceId())
                || !expected.getSourceTitle().equals(actual.getSourceTitle())
                || expected.getSource() != actual.getSource()
                || expected.getType() != actual.getType()
                || !expected.getMessage().equals(actual.getMessage())
                || !expected.getTimestamp().equals(actual.getTimestamp())
                || expected.isRead() != actual.isRead()) {
            throw new AssertionError("Retrieved notification fields differ from expected values.");
        }
    }

    private static void success(String message) {
        System.out.println("SUCCESS: " + message);
    }
}
