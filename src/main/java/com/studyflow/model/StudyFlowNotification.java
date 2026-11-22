package com.studyflow.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Shared notification event. sourceId identifies the task or reminder that emitted it. */
public class StudyFlowNotification {

    public enum Source {
        TASK("Task"),
        REMINDER("Reminder");

        private final String label;

        Source(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum Type {
        UPCOMING_DEADLINE,
        DUE_TODAY,
        OVERDUE,
        COMPLETED,
        REMINDER_DUE
    }

    private final UUID id;
    private final UUID sourceId;
    private final String sourceTitle;
    private final Source source;
    private final Type type;
    private final String message;
    private final LocalDateTime timestamp;
    private boolean read;

    public StudyFlowNotification(UUID sourceId, String sourceTitle, Source source, Type type,
                                 String message, LocalDateTime timestamp) {
        this(UUID.randomUUID(), sourceId, sourceTitle, source, type, message, timestamp, false);
    }

    public StudyFlowNotification(UUID id, UUID sourceId, String sourceTitle, Source source, Type type,
                                 String message, LocalDateTime timestamp, boolean read) {
        this.id = Objects.requireNonNull(id);
        this.sourceId = Objects.requireNonNull(sourceId);
        this.sourceTitle = Objects.requireNonNull(sourceTitle);
        this.source = Objects.requireNonNull(source);
        this.type = Objects.requireNonNull(type);
        this.message = Objects.requireNonNull(message);
        this.timestamp = Objects.requireNonNull(timestamp);
        this.read = read;
    }

    public UUID getId() { return id; }
    public UUID getSourceId() { return sourceId; }
    public String getSourceTitle() { return sourceTitle; }
    public Source getSource() { return source; }
    public Type getType() { return type; }
    public String getMessage() { return message; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public boolean isRead() { return read; }
    public void markRead() { read = true; }
}
