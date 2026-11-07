package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;
import com.studyflow.service.ReminderService;

import java.time.LocalDateTime;

public class ObserverPatternDemo {

    public static void main(String[] args) {

        // 1. Create the Publisher
        Publisher publisher = new Publisher();

        // 2. Create subscribers
        Subscriber desktop = new DesktopNotificationListener();
        Subscriber dashboard = new DashboardListener();

        // 3. Register subscribers
        publisher.subscribe(desktop);
        publisher.subscribe(dashboard);

        // 4. Create ReminderService
        ReminderService reminderService = new ReminderService(publisher);

        // 5. Create a reminder scheduled in the past
        Reminder reminder = new Reminder(
                "Prepare for Database Exam",
                LocalDateTime.now().minusMinutes(1)
        );

// Simulate an already-triggered reminder
        reminder.trigger();

        // 6. Add the reminder to the service
        reminderService.addReminder(reminder);

        // 7. Check due reminders
        reminderService.checkDueReminders();
    }
}
