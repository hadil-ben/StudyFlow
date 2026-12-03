package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.time.Duration;

/** Standard notification: priority style, priority sound played once, disappears automatically. */
public class NormalNotificationStrategy implements NotificationStrategy {

    public static final Duration DEFAULT_DURATION = Duration.ofSeconds(4);

    private final Duration duration;

    public NormalNotificationStrategy() {
        this(DEFAULT_DURATION);
    }

    public NormalNotificationStrategy(Duration duration) {
        this.duration = Validation.positive(duration, "Display duration");
    }

    @Override
    public void deliver(StudyFlowNotification notification, NotificationPriority priority,
                        DeliveryContext context) {
        context.presenter().record(notification);
        context.presenter().show(notification, DisplayOptions.standard(priority, duration));
    }
}
