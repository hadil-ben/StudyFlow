package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

import java.util.List;
import java.util.UUID;

/**
 * UI-facing side of the strategies. Every method may be called from any thread; the JavaFX
 * implementation is responsible for moving UI work to the JavaFX Application Thread.
 */
public interface NotificationPresenter {

    /** Adds the notification to the history / unread badge without any alert. */
    void record(StudyFlowNotification notification);

    /** Shows one alert (popup and, unless silent, sound). */
    void show(StudyFlowNotification notification, DisplayOptions options);

    /** Shows one summary alert for several notifications, from which each one can be viewed. */
    void showSummary(List<StudyFlowNotification> notifications, DisplayOptions options);

    /** True once the user acknowledged or dismissed this notification. */
    boolean isAcknowledged(UUID notificationId);
}
