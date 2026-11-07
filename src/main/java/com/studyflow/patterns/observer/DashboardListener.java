
package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;

public class DashboardListener implements Subscriber {

    @Override
    public void update(Reminder reminder) {

        System.out.println("========== DASHBOARD UPDATE ==========");

        System.out.println("A reminder has been triggered!");
        System.out.println("Reminder ID: " + reminder.getId());
        System.out.println("Message: " + reminder.getMessage());
        System.out.println("Scheduled time: " + reminder.getTriggerTime());

        System.out.println("======================================");
    }
}
