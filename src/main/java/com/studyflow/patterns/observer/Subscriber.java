package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;

public interface Subscriber {

    void update(Reminder reminder);

    default void update(StudyFlowNotification notification) {
        // Subscribers may ignore event sources they do not handle.
    }

}
