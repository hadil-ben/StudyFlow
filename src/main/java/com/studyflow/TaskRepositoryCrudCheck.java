package com.studyflow;

import com.studyflow.model.Task;
import com.studyflow.repository.TaskRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Temporary standalone runner for checking TaskRepository CRUD operations. */
public final class TaskRepositoryCrudCheck {

    private TaskRepositoryCrudCheck() {
    }

    public static void main(String[] args) throws Exception {
        TaskRepository repository = new TaskRepository();
        String uniqueTitle = "CRUD Test Task " + UUID.randomUUID();
        Task task = new Task(
                uniqueTitle,
                "Temporary database test",
                LocalDateTime.now().plusDays(7).withNano(0)
        );

        try {
            repository.saveTask(task);
            Task savedTask = repository.getTaskById(task.getId())
                    .orElseThrow(() -> new AssertionError("SAVE failed: task was not found after saving."));
            verifyTaskFields(task, savedTask);
            success("SAVE: task stored and all fields match.");

            List<Task> allTasks = repository.getAllTasks();
            if (allTasks.stream().noneMatch(listedTask -> listedTask.getId().equals(task.getId()))) {
                throw new AssertionError("READ failed: task was not present in getAllTasks().");
            }
            success("READ: task appears in getAllTasks().");

            task.markCompleted();
            if (!repository.updateTask(task)) {
                throw new AssertionError("UPDATE failed: repository reported no task updated.");
            }
            Task updatedTask = repository.getTaskById(task.getId())
                    .orElseThrow(() -> new AssertionError("UPDATE failed: task was not found after updating."));
            if (updatedTask.getStatus() != Task.Status.COMPLETED) {
                throw new AssertionError("UPDATE failed: status was " + updatedTask.getStatus() + ".");
            }
            success("UPDATE: status persisted as COMPLETED.");

            if (!repository.deleteTask(task.getId())) {
                throw new AssertionError("DELETE failed: repository reported no task deleted.");
            }
            if (repository.getTaskById(task.getId()).isPresent()) {
                throw new AssertionError("DELETE failed: task is still present after deletion.");
            }
            success("DELETE: task removed and getTaskById() returns Optional.empty().");
        } catch (Exception | AssertionError failure) {
            System.err.println("FAILURE: " + failure.getMessage());
            throw failure;
        } finally {
            Optional<Task> remainingTask = repository.getTaskById(task.getId());
            if (remainingTask.isPresent()) {
                repository.deleteTask(task.getId());
                System.out.println("CLEANUP: temporary test task deleted.");
            }
        }
    }

    private static void verifyTaskFields(Task expected, Task actual) {
        if (!expected.getId().equals(actual.getId())
                || !expected.getTitle().equals(actual.getTitle())
                || !expected.getDescription().equals(actual.getDescription())
                || !expected.getDueDate().equals(actual.getDueDate())
                || expected.getStatus() != actual.getStatus()) {
            throw new AssertionError("SAVE failed: retrieved task fields do not match the original task.");
        }
    }

    private static void success(String message) {
        System.out.println("SUCCESS: " + message);
    }
}
