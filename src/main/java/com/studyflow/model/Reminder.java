
package com.studyflow.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Reminder {

    // Attributes (Encapsulation)
    private UUID id;
    private String message;
    private LocalDateTime triggerTime;
    private boolean triggered;
    private boolean cancelled;

    // Constructor
    public Reminder(String message, LocalDateTime triggerTime) {
        this.id = UUID.randomUUID();
        this.message = message;
        this.triggerTime = triggerTime;
        this.triggered = false;
        this.cancelled = false;
    }

    public Reminder(UUID id, String message, LocalDateTime triggerTime,
                    boolean triggered, boolean cancelled) {
        this.id = id;
        this.message = message;
        this.triggerTime = triggerTime;
        this.triggered = triggered;
        this.cancelled = cancelled;
    }

    // Getters
    public UUID getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTriggerTime() {
        return triggerTime;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    // Business methods
    public void trigger() {
        if (!cancelled) {
            triggered = true;
        }
    }

    public void reschedule(LocalDateTime newTime) {
        if (triggered || cancelled) {
            throw new IllegalStateException(
                    "Cannot reschedule this reminder."
            );
        }

        this.triggerTime = newTime;
    }

    public void cancel() {
        if (!triggered) {
            cancelled = true;
        }
    }
}
