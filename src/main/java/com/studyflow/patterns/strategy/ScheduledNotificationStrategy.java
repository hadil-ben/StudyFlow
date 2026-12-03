package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Delivers the alert at a given date and time. Invalid times are rejected when the strategy is
 * created; if the chosen time has already passed when a notification arrives (a long-lived
 * strategy), the alert is delivered immediately rather than lost. Pending alerts can be cancelled
 * with {@code NotificationManager.cancel(id)}.
 */
public class ScheduledNotificationStrategy implements NotificationStrategy {

    private final Supplier<LocalDateTime> deliveryTime;
    private final Duration displayDuration = NormalNotificationStrategy.DEFAULT_DURATION;

    private ScheduledNotificationStrategy(Supplier<LocalDateTime> deliveryTime) {
        this.deliveryTime = deliveryTime;
    }

    /** Delivers at an absolute time, which must be in the future. */
    public static ScheduledNotificationStrategy at(LocalDateTime when) {
        Objects.requireNonNull(when, "Scheduled time cannot be null.");
        if (!when.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Scheduled time must be in the future.");
        }
        return new ScheduledNotificationStrategy(() -> when);
    }

    /** Delivers each notification a fixed delay after it arrives. */
    public static ScheduledNotificationStrategy after(Duration delay) {
        Validation.positive(delay, "Delay");
        return new ScheduledNotificationStrategy(() -> LocalDateTime.now().plus(delay));
    }

    @Override
    public void deliver(StudyFlowNotification notification, NotificationPriority priority,
                        DeliveryContext context) {
        Duration wait = Duration.between(LocalDateTime.now(), deliveryTime.get());
        context.presenter().record(notification);
        if (wait.isNegative() || wait.isZero()) {
            context.presenter().show(notification, DisplayOptions.standard(priority, displayDuration));
            return;
        }
        context.scheduler().schedule(this, notification.getId(), wait, () ->
                context.presenter().show(notification, DisplayOptions.standard(priority, displayDuration)));
    }
}
