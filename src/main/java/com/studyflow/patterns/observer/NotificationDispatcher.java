
package com.studyflow.patterns.observer;

import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationDispatcher {

    private final List<NotificationReceiver> subscribers = new ArrayList<>();

    // Register a subscriber
    public void subscribe(NotificationReceiver subscriber) {
        Objects.requireNonNull(subscriber);

        if (!subscribers.contains(subscriber)) {
            subscribers.add(subscriber);
        }
    }

    // Remove a subscriber
    public void unsubscribe(NotificationReceiver subscriber) {
        subscribers.remove(subscriber);
    }

    // Notify all subscribers
    public void notifySubscribers(Reminder reminder) {

        for (NotificationReceiver subscriber : List.copyOf(subscribers)) {
            subscriber.update(reminder);
        }
    }

    public void notifySubscribers(StudyFlowNotification notification) {
        for (NotificationReceiver subscriber : List.copyOf(subscribers)) {
            subscriber.update(notification);
        }
    }
}
