package com.studyflow.patterns.factory;

import com.studyflow.model.StudyFlowNotification;

import java.time.LocalDateTime;
import java.util.UUID;

/** Creates notification products through a subclass-defined factory method. */
public abstract class NotificationCreator {

    public final StudyFlowNotification createNotification(UUID sourceId, String sourceTitle,
                                                           StudyFlowNotification.Type type,
                                                           String message) {
        return createProduct(sourceId, sourceTitle, type, message, LocalDateTime.now());
    }

    protected abstract StudyFlowNotification createProduct(UUID sourceId, String sourceTitle,
                                                            StudyFlowNotification.Type type,
                                                            String message,
                                                            LocalDateTime timestamp);
}
