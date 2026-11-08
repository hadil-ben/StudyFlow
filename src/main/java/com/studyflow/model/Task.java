package com.studyflow.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Task {

    public enum Status {
        PENDING,
        COMPLETED
    }

    private final UUID id;
    private final String title;
    private final String description;
    private final LocalDateTime dueDate;
    private volatile Status status;

    public Task(String title, String description, LocalDateTime dueDate) {
        this(UUID.randomUUID(), title, description, dueDate, Status.PENDING);
    }

    public Task(UUID id, String title, String description, LocalDateTime dueDate, Status status) {
        this.id = Objects.requireNonNull(id, "Task ID cannot be null.");
        this.title = requireText(title, "Task title cannot be empty.");
        this.description = description == null ? "" : description.trim();
        this.dueDate = Objects.requireNonNull(dueDate, "Task deadline cannot be null.");
        this.status = Objects.requireNonNull(status, "Task status cannot be null.");
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getDueDate() {
        return dueDate;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isOverdue() {
        return status == Status.PENDING && dueDate.isBefore(LocalDateTime.now());
    }

    public void markCompleted() {
        status = Status.COMPLETED;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
