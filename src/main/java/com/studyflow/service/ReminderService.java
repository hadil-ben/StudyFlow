package com.studyflow.service;

import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;
import com.studyflow.patterns.observer.NotificationDispatcher;
import com.studyflow.patterns.factory.ReminderNotificationCreator;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class ReminderService {

    private final NotificationDispatcher publisher;
    private final ReminderNotificationCreator notificationCreator;

    // Stores reminders using their unique IDs
    private final Map<UUID, Reminder> reminders = new LinkedHashMap<>();

    // Constructor injection
    public ReminderService(NotificationDispatcher publisher, ReminderNotificationCreator notificationCreator) {
        if (publisher == null) {
            throw new IllegalArgumentException("Notification dispatcher cannot be null.");
        }
        if (notificationCreator == null) {
            throw new IllegalArgumentException("Reminder notification creator cannot be null.");
        }

        this.publisher = publisher;
        this.notificationCreator = notificationCreator;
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

        reminders.put(id, reminder);
    }

    // Remove a reminder using its ID
    public synchronized void removeReminder(UUID id) {
        if (id != null) {
            reminders.remove(id);
        }
    }

    // Check all reminders and trigger those that are due
    public synchronized void checkDueReminders() {

        LocalDateTime now = LocalDateTime.now();

        for (Reminder reminder : reminders.values()) {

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

        // Update state before notifying subscribers
        reminder.trigger();

        publisher.notifySubscribers(reminder);
        publisher.notifySubscribers(notificationCreator.createNotification(reminder.getId(),
                reminder.getMessage(), StudyFlowNotification.Type.REMINDER_DUE,
                "Your reminder is due."));
    }
}
