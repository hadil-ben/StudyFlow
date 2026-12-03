package com.studyflow.patterns.strategy;

import java.util.Objects;

/** What a strategy needs to deliver a notification. */
public record DeliveryContext(NotificationPresenter presenter, NotificationScheduler scheduler) {

    public DeliveryContext {
        Objects.requireNonNull(presenter, "Presenter cannot be null.");
        Objects.requireNonNull(scheduler, "Scheduler cannot be null.");
    }
}
