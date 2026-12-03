package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Groups notifications that arrive close together into one summary alert instead of one popup
 * each. Every notification is still recorded individually, so the user can open the list and
 * view them one by one from the summary.
 */
public class GroupedNotificationStrategy implements NotificationStrategy {

    public static final Duration DEFAULT_WINDOW = Duration.ofSeconds(3);
    public static final int DEFAULT_MAX_GROUP_SIZE = 5;

    private final Duration window;
    private final int maxGroupSize;
    private final Duration displayDuration = Duration.ofSeconds(6);
    private final UUID flushKey = UUID.randomUUID();
    private final List<StudyFlowNotification> buffer = new ArrayList<>();
    private NotificationPriority highest = NotificationPriority.NORMAL;

    public GroupedNotificationStrategy() {
        this(DEFAULT_WINDOW, DEFAULT_MAX_GROUP_SIZE);
    }

    /**
     * @param window       quiet time after the last notification before the summary is shown
     * @param maxGroupSize group size that triggers the summary immediately
     */
    public GroupedNotificationStrategy(Duration window, int maxGroupSize) {
        this.window = Validation.positive(window, "Grouping window");
        if (maxGroupSize < 2) {
            throw new IllegalArgumentException("A group needs at least 2 notifications.");
        }
        this.maxGroupSize = maxGroupSize;
    }

    @Override
    public void deliver(StudyFlowNotification notification, NotificationPriority priority,
                        DeliveryContext context) {
        context.presenter().record(notification);
        Group ready = null;
        synchronized (this) {
            buffer.add(notification);
            if (priority.compareTo(highest) > 0) {
                highest = priority;
            }
            if (buffer.size() >= maxGroupSize) {
                ready = drain();
                context.scheduler().cancel(flushKey);
            } else {
                context.scheduler().schedule(this, flushKey, window, () -> flush(context));
            }
        }
        if (ready != null) {
            present(ready, context);
        }
    }

    private void flush(DeliveryContext context) {
        Group group;
        synchronized (this) {
            group = drain();
        }
        if (group != null) {
            present(group, context);
        }
    }

    private Group drain() {
        if (buffer.isEmpty()) {
            return null;
        }
        Group group = new Group(List.copyOf(buffer), highest);
        buffer.clear();
        highest = NotificationPriority.NORMAL;
        return group;
    }

    private void present(Group group, DeliveryContext context) {
        DisplayOptions options = DisplayOptions.standard(group.priority(), displayDuration);
        if (group.items().size() == 1) {
            context.presenter().show(group.items().get(0), options);
        } else {
            context.presenter().showSummary(group.items(), options);
        }
    }

    @Override
    public synchronized void deactivate(DeliveryContext context) {
        buffer.clear();
        highest = NotificationPriority.NORMAL;
        context.scheduler().cancelOwner(this);
    }

    private record Group(List<StudyFlowNotification> items, NotificationPriority priority) {
    }
}
