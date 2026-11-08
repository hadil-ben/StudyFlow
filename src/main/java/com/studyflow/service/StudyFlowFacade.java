package com.studyflow.service;

import com.studyflow.model.Reminder;
import com.studyflow.model.Task;

import java.util.List;
import java.util.UUID;

/** Provides a single application-facing entry point to task and reminder services. */
public class StudyFlowFacade {

    private final TaskService taskService;
    private final ReminderService reminderService;

    public StudyFlowFacade(TaskService taskService, ReminderService reminderService) {
        if (taskService == null) {
            throw new IllegalArgumentException("Task service cannot be null.");
        }
        if (reminderService == null) {
            throw new IllegalArgumentException("Reminder service cannot be null.");
        }
        this.taskService = taskService;
        this.reminderService = reminderService;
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

    public void checkTaskNotifications() {
        taskService.checkTaskNotifications();
    }

    public void checkDueReminders() {
        reminderService.checkDueReminders();
    }
}
