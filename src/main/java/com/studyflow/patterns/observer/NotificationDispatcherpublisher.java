
package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationDispatcherpublisher {

    private final List<NotificationReceiverSubscriber> subscribers = new ArrayList<>();

    // Register a subscriber
    public void subscribe(NotificationReceiverSubscriber subscriber) {
        Objects.requireNonNull(subscriber);

        if (!subscribers.contains(subscriber)) {
            subscribers.add(subscriber);
        }
    }

    // Remove a subscriber
    public void unsubscribe(NotificationReceiverSubscriber subscriber) {
        subscribers.remove(subscriber);
    }

    // Notify all subscribers
    public void notifySubscribers(Reminder reminder) {

        for (NotificationReceiverSubscriber subscriber : List.copyOf(subscribers)) {
            subscriber.update(reminder);
        }
    }

    public void notifySubscribers(StudyFlowNotification notification) {
        for (NotificationReceiverSubscriber subscriber : List.copyOf(subscribers)) {
            subscriber.update(notification);
        }
    }
}
