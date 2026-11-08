
package com.studyflow.patterns.observer;

import com.studyflow.controller.DashboardController;
import com.studyflow.model.Reminder;

public class DashboardListener implements Subscriber {

    private final DashboardController dashboardController;

    public DashboardListener(DashboardController dashboardController) {
        this.dashboardController = dashboardController;
    }

    @Override
    public void update(Reminder reminder) {
        dashboardController.displayReminder(reminder);
    }
}
