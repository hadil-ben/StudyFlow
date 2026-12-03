
package com.studyflow.patterns.observer;

import com.studyflow.controller.DashboardController;
import com.studyflow.model.Reminder;

public class DashboardNotificationHandler implements NotificationReceiverSubscriber {

    private final DashboardController dashboardController;

    public DashboardNotificationHandler(DashboardController dashboardController) {
        this.dashboardController = dashboardController;
    }

    @Override
    public void update(Reminder reminder) {
        dashboardController.displayReminder(reminder);
    }
}
