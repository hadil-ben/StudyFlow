package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.util.Objects;
import java.util.UUID;

/**
 * Strategy context. It only holds the current {@link NotificationStrategy} and delegates to it;
 * no delivery algorithm lives here. The strategy can be replaced at any time with
 * {@link #setStrategy(NotificationStrategy)}.
 */
public class NotificationManager implements AutoCloseable {

    private final NotificationScheduler scheduler = new NotificationScheduler();
    private final DeliveryContext context;
    private volatile NotificationStrategy strategy;

    public NotificationManager(NotificationStrategy strategy, NotificationPresenter presenter) {
        this.strategy = Objects.requireNonNull(strategy, "Strategy cannot be null.");
        this.context = new DeliveryContext(presenter, scheduler);
    }

    public synchronized void setStrategy(NotificationStrategy newStrategy) {
        Objects.requireNonNull(newStrategy, "Strategy cannot be null.");
        NotificationStrategy previous = strategy;
        strategy = newStrategy;
        if (previous != newStrategy) {
            previous.deactivate(context);
        }
    }

    public NotificationStrategy getStrategy() {
        return strategy;
    }

    /** Sends with the priority derived from the notification type. */
    public void sendNotification(StudyFlowNotification notification) {
        Objects.requireNonNull(notification, "Notification cannot be null.");
        sendNotification(notification, NotificationPriority.defaultFor(notification));
    }

    public void sendNotification(StudyFlowNotification notification, NotificationPriority priority) {
        Objects.requireNonNull(notification, "Notification cannot be null.");
        Objects.requireNonNull(priority, "Priority cannot be null.");
        strategy.deliver(notification, priority, context);
    }

    /** Cancels any pending repeat or scheduled alert of this notification. */
    public boolean cancel(UUID notificationId) {
        return scheduler.cancel(notificationId);
    }

    @Override
    public void close() {
        scheduler.close();
    }
}
