package com.studyflow.service;

import com.studyflow.model.StudyFlowNotification;
import com.studyflow.repository.NotificationRepository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Coordinates persistence and in-memory access to notification history. */
public class NotificationService {

    private final NotificationRepository repository;
    private final Map<UUID, StudyFlowNotification> notifications = new LinkedHashMap<>();
    private final Set<EventKey> eventKeys = new LinkedHashSet<>();

    public NotificationService() {
        this(new NotificationRepository());
    }

    public NotificationService(NotificationRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Notification repository cannot be null.");
        try {
            for (StudyFlowNotification notification : repository.getAllNotifications()) {
                EventKey eventKey = eventKeyOf(notification);
                if (eventKeys.add(eventKey)) {
                    notifications.put(notification.getId(), notification);
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load notification history from the database.", exception);
        }
    }

    /** Saves a new event. Returns false if this source/type event was already saved. */
    public synchronized boolean saveNotification(StudyFlowNotification notification) {
        Objects.requireNonNull(notification, "Notification cannot be null.");
        EventKey eventKey = eventKeyOf(notification);
        if (eventKeys.contains(eventKey) || notifications.containsKey(notification.getId())) {
            return false;
        }

        try {
            if (repository.hasNotificationForEvent(notification.getSourceId(),
                    notification.getSource(), notification.getType())) {
                eventKeys.add(eventKey);
                return false;
            }
            repository.saveNotification(notification);
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save notification to the database.", exception);
        }

        notifications.put(notification.getId(), notification);
        eventKeys.add(eventKey);
        return true;
    }

    /** Returns notification history newest first as an immutable snapshot. */
    public synchronized List<StudyFlowNotification> getAllNotifications() {
        List<StudyFlowNotification> history = new ArrayList<>(notifications.values());
        history.sort((left, right) -> right.getTimestamp().compareTo(left.getTimestamp()));
        return List.copyOf(history);
    }

    public synchronized boolean markNotificationAsRead(UUID id) {
        StudyFlowNotification notification = notifications.get(id);
        if (notification == null) {
            return false;
        }
        if (notification.isRead()) {
            return true;
        }

        try {
            if (!repository.updateReadStatus(id, true)) {
                throw new IllegalStateException("Notification was not found in the database while marking it read.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not update notification read status in the database.", exception);
        }
        notification.markRead();
        return true;
    }

    public synchronized void markAllNotificationsAsRead() {
        try {
            repository.markAllAsRead();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not mark all notifications read in the database.", exception);
        }
        notifications.values().forEach(StudyFlowNotification::markRead);
    }

    public synchronized boolean deleteNotification(UUID id) {
        StudyFlowNotification notification = notifications.get(id);
        if (notification == null) {
            return false;
        }
        try {
            if (!repository.deleteNotification(id)) {
                throw new IllegalStateException("Notification was not found in the database while deleting it.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not delete notification from the database.", exception);
        }
        notifications.remove(id);
        eventKeys.remove(eventKeyOf(notification));
        return true;
    }

    private EventKey eventKeyOf(StudyFlowNotification notification) {
        return new EventKey(notification.getSourceId(), notification.getSource(), notification.getType());
    }

    private record EventKey(UUID sourceId, StudyFlowNotification.Source source,
                            StudyFlowNotification.Type type) {
    }
}
