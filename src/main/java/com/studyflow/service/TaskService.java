package com.studyflow.service;

import com.studyflow.model.Task;
import com.studyflow.model.StudyFlowNotification;
import com.studyflow.patterns.observer.NotificationDispatcher;
import com.studyflow.patterns.factory.TaskNotificationCreator;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TaskService {

    private final Map<UUID, Task> tasks = new LinkedHashMap<>();
    private final Map<UUID, java.util.Set<StudyFlowNotification.Type>> sentNotifications = new LinkedHashMap<>();
    private final NotificationDispatcher publisher;
    private final TaskNotificationCreator notificationCreator;

    public TaskService(NotificationDispatcher publisher, TaskNotificationCreator notificationCreator) {
        if (publisher == null) {
            throw new IllegalArgumentException("Notification dispatcher cannot be null.");
        }
        if (notificationCreator == null) {
            throw new IllegalArgumentException("Task notification creator cannot be null.");
        }
        this.publisher = publisher;
        this.notificationCreator = notificationCreator;
    }

    public synchronized void addTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null.");
        }
        if (tasks.putIfAbsent(task.getId(), task) != null) {
            throw new IllegalArgumentException("Task already exists.");
        }
        checkTaskNotifications();
    }

    public synchronized List<Task> getAllTasks() {
        return List.copyOf(tasks.values());
    }

    public synchronized boolean markTaskCompleted(UUID taskId) {
        Task task = tasks.get(taskId);
        if (task == null) {
            return false;
        }
        if (task.getStatus() == Task.Status.COMPLETED) {
            return false;
        }
        task.markCompleted();
        publishOnce(task, StudyFlowNotification.Type.COMPLETED, "Task completed.");
        return true;
    }

    public synchronized boolean deleteTask(UUID taskId) {
        return taskId != null && tasks.remove(taskId) != null;
    }

    public synchronized List<Task> getOverdueTasks() {
        List<Task> overdueTasks = new ArrayList<>();
        for (Task task : tasks.values()) {
            if (task.isOverdue()) {
                overdueTasks.add(task);
            }
        }
        return List.copyOf(overdueTasks);
    }

    public synchronized void checkTaskNotifications() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        for (Task task : tasks.values()) {
            if (task.getStatus() == Task.Status.COMPLETED) {
                continue;
            }
            if (task.isOverdue()) {
                publishOnce(task, StudyFlowNotification.Type.OVERDUE, "This task is overdue.");
            } else if (task.getDueDate().toLocalDate().equals(today)) {
                publishOnce(task, StudyFlowNotification.Type.DUE_TODAY, "This task is due today.");
            } else if (task.getDueDate().isAfter(now)
                    && !task.getDueDate().isAfter(now.plusDays(1))) {
                publishOnce(task, StudyFlowNotification.Type.UPCOMING_DEADLINE,
                        "This task deadline is coming up.");
            }
        }
    }

    private void publishOnce(Task task, StudyFlowNotification.Type type, String message) {
        java.util.Set<StudyFlowNotification.Type> sent = sentNotifications.computeIfAbsent(
                task.getId(), ignored -> new java.util.HashSet<>());
        if (sent.add(type)) {
            publisher.notifySubscribers(notificationCreator.createNotification(task.getId(),
                    task.getTitle(), type, message));
        }
    }
}
