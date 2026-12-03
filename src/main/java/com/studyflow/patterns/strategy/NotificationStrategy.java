package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

/** Strategy interface: one way of delivering a notification. */
public interface NotificationStrategy {

    void deliver(StudyFlowNotification notification, NotificationPriority priority,
                 DeliveryContext context);

    /**
     * Called when the manager switches away from this strategy. Strategies drop the pending work
     * that could otherwise contradict the new strategy (for example repeats after switching to
     * silent mode).
     */
    default void deactivate(DeliveryContext context) {
    }
}
