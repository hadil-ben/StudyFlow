package com.studyflow.patterns.strategy;

import com.studyflow.model.StudyFlowNotification;

/**
 * How important a notification is. Priority only describes appearance, sound and the default
 * repetition count; it never decides HOW a notification is delivered (that is the strategy's job).
 */
public enum NotificationPriority {
    NORMAL("priority-normal", SoundCue.NORMAL, 1),
    IMPORTANT("priority-important", SoundCue.IMPORTANT, 2),
    URGENT("priority-urgent", SoundCue.EMERGENCY, 3),
    CRITICAL("priority-critical", SoundCue.CRITICAL_ALERT, NotificationPriority.UNTIL_ACKNOWLEDGED);

    /** Repetition marker: repeat until acknowledged, always bounded by the strategy's maximum. */
    public static final int UNTIL_ACKNOWLEDGED = Integer.MAX_VALUE;

    private final String styleClass;
    private final SoundCue sound;
    private final int repetitions;

    NotificationPriority(String styleClass, SoundCue sound, int repetitions) {
        this.styleClass = styleClass;
        this.sound = sound;
        this.repetitions = repetitions;
    }

    public String styleClass() {
        return styleClass;
    }

    public SoundCue sound() {
        return sound;
    }

    /** Number of displays wanted by this priority when a repeating strategy is used. */
    public int repetitions() {
        return repetitions;
    }

    /** Default priority derived from the notification type. */
    public static NotificationPriority defaultFor(StudyFlowNotification notification) {
        return switch (notification.getType()) {
            case OVERDUE -> URGENT;
            case DUE_TODAY, REMINDER_DUE -> IMPORTANT;
            case UPCOMING_DEADLINE, COMPLETED -> NORMAL;
        };
    }
}
