package com.studyflow.patterns.observer;

import com.studyflow.controller.NotificationCenterController;
import com.studyflow.model.StudyFlowNotification;

public class NotificationCenterHandler implements NotificationReceiverSubscriber {

    private final NotificationCenterController controller;

    public NotificationCenterHandler(NotificationCenterController controller) {
        this.controller = controller;
    }

    @Override
    public void update(com.studyflow.model.Reminder reminder) {
        // Reminder dashboard updates use DashboardNotificationHandler's reminder event path.
    }

    @Override
    public void update(StudyFlowNotification notification) {
        controller.receive(notification);
    }
}
