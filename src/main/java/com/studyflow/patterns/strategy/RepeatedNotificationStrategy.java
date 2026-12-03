package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shows a notification several times. The number of displays is either fixed by the constructor or
 * taken from the priority (1, 2, 3, or "until acknowledged" for CRITICAL), and is ALWAYS capped by
 * {@code maxRepetitions}. Repeating stops as soon as the user acknowledges or dismisses it.
 */
public class RepeatedNotificationStrategy implements NotificationStrategy {

    public static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(30);
    public static final int DEFAULT_MAX_REPETITIONS = 10;
    /** Absolute ceiling: no configuration can make a notification repeat forever. */
    public static final int HARD_LIMIT = 50;

    private final int repeatCount;
    private final Duration interval;
    private final Duration displayDuration = NormalNotificationStrategy.DEFAULT_DURATION;
    private final int maxRepetitions;
    private final Set<UUID> active = ConcurrentHashMap.newKeySet();

    /** Priority-driven repetition every 30 seconds, at most 10 displays. */
    public RepeatedNotificationStrategy() {
        this(0, DEFAULT_INTERVAL, DEFAULT_MAX_REPETITIONS);
    }

    /**
     * @param repeatCount    total displays; 0 means "use the priority's repetition count"
     * @param interval       delay between two displays
     * @param maxRepetitions strict upper bound of displays (1 to {@link #HARD_LIMIT})
     */
    public RepeatedNotificationStrategy(int repeatCount, Duration interval, int maxRepetitions) {
        if (repeatCount < 0) {
            throw new IllegalArgumentException("Repeat count cannot be negative.");
        }
        if (maxRepetitions < 1 || maxRepetitions > HARD_LIMIT) {
            throw new IllegalArgumentException("Maximum repetitions must be between 1 and " + HARD_LIMIT + ".");
        }
        this.repeatCount = repeatCount;
        this.interval = Validation.positive(interval, "Repeat interval");
        this.maxRepetitions = maxRepetitions;
    }

    @Override
    public void deliver(StudyFlowNotification notification, NotificationPriority priority,
                        DeliveryContext context) {
        int wanted = repeatCount > 0 ? repeatCount : priority.repetitions();
        int total = Math.min(wanted, maxRepetitions);
        DisplayOptions options = DisplayOptions.standard(priority, displayDuration);

        context.presenter().record(notification);
        context.presenter().show(notification, options);
        if (total > 1) {
            scheduleNext(notification, options, context, total - 1);
        }
    }

    private void scheduleNext(StudyFlowNotification notification, DisplayOptions options,
                              DeliveryContext context, int remaining) {
        UUID id = notification.getId();
        active.add(id);
        context.scheduler().schedule(this, id, interval, () -> {
            if (context.presenter().isAcknowledged(id)) {
                active.remove(id);
                return;
            }
            context.presenter().show(notification, options);
            if (remaining > 1) {
                scheduleNext(notification, options, context, remaining - 1);
            } else {
                active.remove(id);
            }
        });
    }

    @Override
    public void deactivate(DeliveryContext context) {
        active.clear();
        context.scheduler().cancelOwner(this);
    }
}
