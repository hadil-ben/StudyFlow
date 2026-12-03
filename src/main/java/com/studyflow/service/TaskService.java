package com.studyflow.service;

import com.studyflow.model.Task;
import com.studyflow.model.StudyFlowNotification;
import com.studyflow.patterns.factory.TaskNotificationCreator;
import com.studyflow.patterns.strategy.NotificationManager;
import com.studyflow.repository.TaskRepository;

import java.sql.SQLException;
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
    private final NotificationManager notificationManager;
    private final TaskNotificationCreator notificationCreator;
    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    public TaskService(NotificationManager notificationManager, TaskNotificationCreator notificationCreator) {
        this(notificationManager, notificationCreator, new TaskRepository(), new NotificationService());
    }

    public TaskService(NotificationManager notificationManager, TaskNotificationCreator notificationCreator,
                       TaskRepository taskRepository) {
        this(notificationManager, notificationCreator, taskRepository, new NotificationService());
    }

    public TaskService(NotificationManager notificationManager, TaskNotificationCreator notificationCreator,
                       TaskRepository taskRepository, NotificationService notificationService) {
        if (notificationManager == null) {
            throw new IllegalArgumentException("Notification manager cannot be null.");
        }
        if (notificationCreator == null) {
            throw new IllegalArgumentException("Task notification creator cannot be null.");
        }
        if (taskRepository == null) {
            throw new IllegalArgumentException("Task repository cannot be null.");
        }
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service cannot be null.");
        }
        this.notificationManager = notificationManager;
        this.notificationCreator = notificationCreator;
        this.taskRepository = taskRepository;
        this.notificationService = notificationService;

        try {
            for (Task task : taskRepository.getAllTasks()) {
                if (tasks.putIfAbsent(task.getId(), task) != null) {
                    throw new IllegalStateException("Duplicate task ID returned from the database: " + task.getId());
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load tasks from the database.", exception);
        }
    }

    NotificationService notificationService() {
        return notificationService;
    }

    public synchronized void addTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null.");
        }
        if (tasks.containsKey(task.getId())) {
            throw new IllegalArgumentException("Task already exists.");
        }
        try {
            taskRepository.saveTask(task);
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save task to the database.", exception);
        }
        tasks.put(task.getId(), task);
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
        Task completedTask = new Task(task.getId(), task.getTitle(), task.getDescription(),
                task.getDueDate(), Task.Status.COMPLETED);
        try {
            if (!taskRepository.updateTask(completedTask)) {
                throw new IllegalStateException("Task was not found in the database while marking it completed.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not update task status in the database.", exception);
        }
        task.markCompleted();
        publishOnce(task, StudyFlowNotification.Type.COMPLETED, "Task completed.");
        return true;
    }

    public synchronized boolean deleteTask(UUID taskId) {
        if (taskId == null || !tasks.containsKey(taskId)) {
            return false;
        }
        try {
            if (!taskRepository.deleteTask(taskId)) {
                throw new IllegalStateException("Task was not found in the database while deleting it.");
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not delete task from the database.", exception);
        }
        tasks.remove(taskId);
        return true;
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
        if (!sent.contains(type)) {
            StudyFlowNotification notification = notificationCreator.createNotification(task.getId(),
                    task.getTitle(), type, message);
            boolean newlySaved = notificationService.saveNotification(notification);
            sent.add(type);
            if (newlySaved) {
                notificationManager.sendNotification(notification);
            }
        }
    }
}
