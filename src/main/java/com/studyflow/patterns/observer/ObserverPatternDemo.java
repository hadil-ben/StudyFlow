package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;
import com.studyflow.service.ReminderService;
import com.studyflow.patterns.factory.ReminderNotificationCreator;

import java.time.LocalDateTime;
import java.util.UUID;

public class ObserverPatternDemo {

    public static void main(String[] args) {

        // 1. Create the notification dispatcher
        NotificationDispatcherpublisher publisher = new NotificationDispatcherpublisher();

        // 2. Create notification receivers
        NotificationReceiverSubscriber desktop = new ReminderNotificationHandler();


        // 3. Register subscribers
        publisher.subscribe(desktop);

        // 4. Create ReminderService
        ReminderService reminderService = new ReminderService(publisher, new ReminderNotificationCreator());

        // 5. Create a reminder scheduled in the past
        Reminder reminder = new Reminder(
                UUID.randomUUID(),
                "Prepare for Database Exam",
                LocalDateTime.now().minusMinutes(1),
                true,
                false
        );

        // 6. Add the reminder to the service
        reminderService.addReminder(reminder);

        // 7. Check due reminders
        reminderService.checkDueReminders();
        reminderService.removeReminder(reminder.getId());
    }
}
