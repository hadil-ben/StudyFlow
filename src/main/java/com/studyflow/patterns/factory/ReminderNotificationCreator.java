package com.studyflow.patterns.factory;

import com.studyflow.model.StudyFlowNotification;

import java.time.LocalDateTime;
import java.util.UUID;

public class ReminderNotificationCreator extends NotificationCreator {

    private static final String REMINDER_DUE_MESSAGE = "Your reminder is due.";

    @Override
    protected StudyFlowNotification createProduct(UUID sourceId, String sourceTitle,
                                                  StudyFlowNotification.Type type,
                                                  String message, LocalDateTime timestamp) {
        if (type != StudyFlowNotification.Type.REMINDER_DUE
                || !REMINDER_DUE_MESSAGE.equals(message)) {
            throw new IllegalArgumentException("Reminder notifications must be REMINDER_DUE events.");
        }
        return new StudyFlowNotification(sourceId, sourceTitle, StudyFlowNotification.Source.REMINDER,
                StudyFlowNotification.Type.REMINDER_DUE, REMINDER_DUE_MESSAGE, timestamp);
    }
}
