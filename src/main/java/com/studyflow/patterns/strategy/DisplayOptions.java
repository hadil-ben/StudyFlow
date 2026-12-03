package com.studyflow.patterns.strategy;

import java.time.Duration;
import java.util.Objects;

/**
 * Describes one display of a notification. {@code sound == null} means silent: the presenter plays
 * a sound only when a cue is present, so a silent strategy can never be overridden by a priority.
 */
public record DisplayOptions(NotificationPriority priority, SoundCue sound, Duration duration,
                             boolean prominent) {

    public DisplayOptions {
        Objects.requireNonNull(priority, "Priority cannot be null.");
        Objects.requireNonNull(duration, "Duration cannot be null.");
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException("Display duration must be positive.");
        }
    }

    /** Standard display: appearance and sound come from the priority. */
    public static DisplayOptions standard(NotificationPriority priority, Duration duration) {
        return new DisplayOptions(priority, priority.sound(), duration, false);
    }

    /** Silent display: priority colors still apply, sound never plays. */
    public static DisplayOptions silent(NotificationPriority priority, Duration duration) {
        return new DisplayOptions(priority, null, duration, false);
    }

    public boolean isSilent() {
        return sound == null;
    }
}
