package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.time.Duration;

/** Prominent popup with a distinctive sound and a configurable duration. */
public class PopupNotificationStrategy implements NotificationStrategy {

    public static final Duration DEFAULT_DURATION = Duration.ofSeconds(8);

    private final Duration duration;

    public PopupNotificationStrategy() {
        this(DEFAULT_DURATION);
    }

    public PopupNotificationStrategy(Duration duration) {
        this.duration = Validation.positive(duration, "Popup duration");
    }

    @Override
    public void deliver(StudyFlowNotification notification, NotificationPriority priority,
                        DeliveryContext context) {
        // NORMAL has no distinctive sound of its own, so the popup chime is used; higher
        // priorities keep their own, louder cue.
        SoundCue cue = priority == NotificationPriority.NORMAL ? SoundCue.POPUP : priority.sound();
        context.presenter().record(notification);
        context.presenter().show(notification, new DisplayOptions(priority, cue, duration, true));
    }
}
