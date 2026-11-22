package com.studyflow.service;

import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;
import com.studyflow.patterns.observer.NotificationDispatcher;
import com.studyflow.patterns.factory.ReminderNotificationCreator;
import com.studyflow.repository.ReminderRepository;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReminderService {

    private final NotificationDispatcher publisher;
    private final ReminderNotificationCreator notificationCreator;
    private final ReminderRepository reminderRepository;
    private final NotificationService notificationService;

    // Stores reminders using their unique IDs
    private final Map<UUID, Reminder> reminders = new LinkedHashMap<>();

    // Constructor injection
    public ReminderService(NotificationDispatcher publisher, ReminderNotificationCreator notificationCreator) {
        this(publisher, notificationCreator, new ReminderRepository(), new NotificationService());
    }

    public ReminderService(NotificationDispatcher publisher, ReminderNotificationCreator notificationCreator,
                           ReminderRepository reminderRepository) {
        this(publisher, notificationCreator, reminderRepository, new NotificationService());
    }

    public ReminderService(NotificationDispatcher publisher, ReminderNotificationCreator notificationCreator,
                           ReminderRepository reminderRepository, NotificationService notificationService) {
        if (publisher == null) {
            throw new IllegalArgumentException("Notification dispatcher cannot be null.");
        }
        if (notificationCreator == null) {
            throw new IllegalArgumentException("Reminder notification creator cannot be null.");
        }
        if (reminderRepository == null) {
            throw new IllegalArgumentException("Reminder repository cannot be null.");
        }
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service cannot be null.");
        }

        this.publisher = publisher;
        this.notificationCreator = notificationCreator;
        this.reminderRepository = reminderRepository;
        this.notificationService = notificationService;

        try {
            for (Reminder reminder : reminderRepository.getAllReminders()) {
                if (reminders.putIfAbsent(reminder.getId(), reminder) != null) {
                    throw new IllegalStateException("Duplicate reminder ID returned from the database: "
                            + reminder.getId());
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load reminders from the database.", exception);
        }
    }

    // Add a reminder
    public synchronized void addReminder(Reminder reminder) {

        if (reminder == null) {
            throw new IllegalArgumentException("Reminder cannot be null.");
        }

        UUID id = reminder.getId();

        if (reminders.containsKey(id)) {
            throw new IllegalArgumentException("Reminder already exists.");
        }

        try {
            reminderRepository.saveReminder(reminder);
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save reminder to the database.", exception);
        }
        reminders.put(id, reminder);
    }

    // Remove a reminder using its ID
    public synchronized void removeReminder(UUID id) {
        if (id == null || !reminders.containsKey(id)) {
            return;
        }
        try {
            if (!reminderRepository.deleteReminder(id)) {
                throw new IllegalStateException("Reminder was not found in the database while deleting it.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not delete reminder from the database.", exception);
        }
        reminders.remove(id);
    }

    public synchronized List<Reminder> getAllReminders() {
        return List.copyOf(reminders.values());
    }

    // Check all reminders and trigger those that are due
    public synchronized void checkDueReminders() {

        LocalDateTime now = LocalDateTime.now();

        for (Reminder reminder : reminders.values()) {
            if (reminder.isTriggered() || reminder.isCancelled()) {
                continue;
            }

            if (reminder.getTriggerTime().isBefore(now)
                    || reminder.getTriggerTime().isEqual(now)) {

                triggerReminder(reminder);
            }
        }
    }

    // Trigger one reminder if it is registered and eligible
    public synchronized void triggerReminder(Reminder reminder) {

        if (reminder == null) {
            return;
        }

        Reminder managedReminder = reminders.get(reminder.getId());

        // Only manage reminders registered in this service
        if (managedReminder != reminder) {
            return;
        }

        // Ignore cancelled or already triggered reminders
        if (reminder.isCancelled() || reminder.isTriggered()) {
            return;
        }

        // Ignore future reminders
        if (reminder.getTriggerTime().isAfter(LocalDateTime.now())) {
            return;
        }

        Reminder triggeredReminder = new Reminder(reminder.getId(), reminder.getMessage(),
                reminder.getTriggerTime(), true, reminder.isCancelled());
        StudyFlowNotification notification = notificationCreator.createNotification(reminder.getId(),
                reminder.getMessage(), StudyFlowNotification.Type.REMINDER_DUE,
                "Your reminder is due.");
        boolean newlySaved = notificationService.saveNotification(notification);
        try {
            if (!reminderRepository.updateReminder(triggeredReminder)) {
                throw new IllegalStateException("Reminder was not found in the database while triggering it.");
            }
        } catch (SQLException exception) {
            IllegalStateException failure = new IllegalStateException(
                    "Could not update reminder state in the database.", exception);
            rollbackNotification(notification, newlySaved, failure);
            throw failure;
        } catch (IllegalStateException failure) {
            rollbackNotification(notification, newlySaved, failure);
            throw failure;
        }

        // Update state before notifying subscribers
        reminder.trigger();

        publisher.notifySubscribers(reminder);
        if (newlySaved) {
            publisher.notifySubscribers(notification);
        }
    }

    private void rollbackNotification(StudyFlowNotification notification, boolean newlySaved,
                                     IllegalStateException failure) {
        if (!newlySaved) {
            return;
        }
        try {
            if (!notificationService.deleteNotification(notification.getId())) {
                failure.addSuppressed(new IllegalStateException(
                        "Could not remove the notification after reminder state persistence failed."));
            }
        } catch (IllegalStateException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
