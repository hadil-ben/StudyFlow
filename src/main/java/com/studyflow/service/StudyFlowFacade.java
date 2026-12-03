package com.studyflow.service;

import com.studyflow.model.Reminder;
import com.studyflow.model.Task;

import java.util.List;
import java.util.UUID;

/** Provides a single application-facing entry point to task and reminder services. */
public class StudyFlowFacade {

    private final TaskService taskService;
    private final ReminderService reminderService;
    private final NotificationService notificationService;

    public StudyFlowFacade(TaskService taskService, ReminderService reminderService) {
        this(taskService, reminderService, taskService == null ? null : taskService.notificationService());
    }

    public StudyFlowFacade(TaskService taskService, ReminderService reminderService,
                           NotificationService notificationService) {
        if (taskService == null) {
            throw new IllegalArgumentException("Task service cannot be null.");
        }
        if (reminderService == null) {
            throw new IllegalArgumentException("Reminder service cannot be null.");
        }
        if (notificationService == null) {
            throw new IllegalArgumentException("Notification service cannot be null.");
        }
        this.taskService = taskService;
        this.reminderService = reminderService;
        this.notificationService = notificationService;
    }

    public void addTask(Task task) {
        taskService.addTask(task);
    }

    public List<Task> getAllTasks() {
        return taskService.getAllTasks();
    }

    public boolean markTaskCompleted(UUID taskId) {
        return taskService.markTaskCompleted(taskId);
    }

    public boolean deleteTask(UUID taskId) {
        return taskService.deleteTask(taskId);
    }

    public void addReminder(Reminder reminder) {
        reminderService.addReminder(reminder);
    }

    public List<Reminder> getAllReminders() {
        return reminderService.getAllReminders();
    }

    public List<com.studyflow.model.StudyFlowNotification> getAllNotifications() {
        return notificationService.getAllNotifications();
    }

    public boolean markNotificationAsRead(UUID notificationId) {
        return notificationService.markNotificationAsRead(notificationId);
    }

    public void markAllNotificationsAsRead() {
        notificationService.markAllNotificationsAsRead();
    }

    public void checkTaskNotifications() {
        taskService.checkTaskNotifications();
    }

    /** Triggers due reminders and returns the ones triggered by this call. */
    public List<Reminder> checkDueReminders() {
        return reminderService.checkDueReminders();
    }
}
