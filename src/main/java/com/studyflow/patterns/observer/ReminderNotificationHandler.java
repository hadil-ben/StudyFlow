
package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;

public class ReminderNotificationHandler implements NotificationReceiverSubscriber {

    @Override
    public void update(Reminder reminder) {

        System.out.println("DESKTOP NOTIFICATION");
        System.out.println("Reminder: " + reminder.getMessage());
        System.out.println("Time: " + reminder.getTriggerTime());
    }
}
