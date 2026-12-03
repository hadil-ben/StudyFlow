package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.time.Duration;

/**
 * Visual-only notification for lectures, meetings or quiet hours: no sound, no repetition. The
 * absence of a {@link SoundCue} is what guarantees silence, whatever the priority is.
 */
public class SilentNotificationStrategy implements NotificationStrategy {

    public static final Duration DEFAULT_DURATION = Duration.ofSeconds(4);

    private final Duration duration;

    public SilentNotificationStrategy() {
        this(DEFAULT_DURATION);
    }

    public SilentNotificationStrategy(Duration duration) {
        this.duration = Validation.positive(duration, "Display duration");
    }

    @Override
    public void deliver(StudyFlowNotification notification, NotificationPriority priority,
                        DeliveryContext context) {
        context.presenter().record(notification);
        context.presenter().show(notification, DisplayOptions.silent(priority, duration));
    }
}
