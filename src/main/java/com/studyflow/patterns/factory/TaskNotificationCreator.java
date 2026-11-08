package com.studyflow.patterns.factory;

import com.studyflow.model.StudyFlowNotification;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.UUID;

public class TaskNotificationCreator extends NotificationCreator {

    private static final EnumSet<StudyFlowNotification.Type> TASK_TYPES = EnumSet.of(
            StudyFlowNotification.Type.UPCOMING_DEADLINE,
            StudyFlowNotification.Type.DUE_TODAY,
            StudyFlowNotification.Type.OVERDUE,
            StudyFlowNotification.Type.COMPLETED);

    @Override
    protected StudyFlowNotification createProduct(UUID sourceId, String sourceTitle,
                                                  StudyFlowNotification.Type type,
                                                  String message, LocalDateTime timestamp) {
        if (!TASK_TYPES.contains(type)) {
            throw new IllegalArgumentException("Unsupported task notification type: " + type);
        }
        return new StudyFlowNotification(sourceId, sourceTitle, StudyFlowNotification.Source.TASK,
                type, message, timestamp);
    }
}
