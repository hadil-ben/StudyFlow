package com.studyflow;

import com.studyflow.controller.NotificationCenterController;
import com.studyflow.model.Reminder;
import com.studyflow.model.StudyFlowNotification;
import com.studyflow.model.Task;
import com.studyflow.patterns.factory.ReminderNotificationCreator;
import com.studyflow.patterns.factory.TaskNotificationCreator;
import com.studyflow.patterns.strategy.DisplayOptions;
import com.studyflow.patterns.strategy.NormalNotificationStrategy;
import com.studyflow.patterns.strategy.NotificationManager;
import com.studyflow.patterns.strategy.NotificationPresenter;
import com.studyflow.repository.DatabaseManager;
import com.studyflow.repository.NotificationRepository;
import com.studyflow.repository.ReminderRepository;
import com.studyflow.repository.TaskRepository;
import com.studyflow.service.NotificationService;
import com.studyflow.service.ReminderService;
import com.studyflow.service.TaskService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Temporary end-to-end checks for notification persistence behavior. */
public class NotificationPersistenceIntegrationCheck extends Application {

    private static UUID taskId;
    private static UUID reminderId;
    private static UUID multipleTypeTaskId;
    private static Throwable uiFailure;

    public static void main(String[] args) throws Exception {
        runPersistenceChecks();
        launch(args);
        if (uiFailure != null) {
            throw new AssertionError("Notification history restore check failed.", uiFailure);
        }
    }

    private static void runPersistenceChecks() throws Exception {
        DatabaseManager.initializeDatabase();
        NotificationRepository notificationRepository = new NotificationRepository();
        ReminderRepository reminderRepository = new ReminderRepository();
        TaskRepository taskRepository = new TaskRepository();
        taskId = UUID.randomUUID();
        reminderId = UUID.randomUUID();
        multipleTypeTaskId = UUID.randomUUID();

        try {
            verifyDifferentNotificationTypesAreAllowed(notificationRepository);
            verifyTaskNotificationPersistsBeforeBroadcastAndDeduplicatesAfterRestart(
                    notificationRepository, taskRepository);
            verifyReminderNotificationPersistenceAndRestartDeduplication(
                    notificationRepository, reminderRepository);
            System.out.println("SUCCESS: task and reminder notifications persist before their notification-event broadcasts.");
        } finally {
            for (StudyFlowNotification notification : notificationRepository.getAllNotifications()) {
                if (notification.getSourceId().equals(taskId)
                        || notification.getSourceId().equals(reminderId)
                        || notification.getSourceId().equals(multipleTypeTaskId)) {
                    notificationRepository.deleteNotification(notification.getId());
                }
            }
            taskRepository.deleteTask(taskId);
            reminderRepository.deleteReminder(reminderId);
        }
    }

    private static void verifyDifferentNotificationTypesAreAllowed(NotificationRepository repository)
            throws Exception {
        NotificationService service = new NotificationService(repository);
        StudyFlowNotification upcoming = notification(multipleTypeTaskId,
                StudyFlowNotification.Type.UPCOMING_DEADLINE);
        StudyFlowNotification completed = notification(multipleTypeTaskId,
                StudyFlowNotification.Type.COMPLETED);
        if (!service.saveNotification(upcoming) || !service.saveNotification(completed)) {
            throw new AssertionError("Different notification types for the same task were not both saved.");
        }
        NotificationService reloaded = new NotificationService(repository);
        if (reloaded.getAllNotifications().stream()
                .filter(item -> item.getSourceId().equals(multipleTypeTaskId)).count() != 2) {
            throw new AssertionError("Different task notification types did not both reload.");
        }
        System.out.println("SUCCESS: different notification types for the same task are retained.");
    }

    private static void verifyTaskNotificationPersistsBeforeBroadcastAndDeduplicatesAfterRestart(
            NotificationRepository notificationRepository, TaskRepository taskRepository) throws Exception {
        AtomicInteger broadcasts = new AtomicInteger();
        NotificationManager dispatcher = new NotificationManager(new NormalNotificationStrategy(),
                new NotificationPresenter() {
            @Override
            public void record(StudyFlowNotification notification) {
                try {
                    if (notificationRepository.getNotificationById(notification.getId()).isEmpty()) {
                        throw new AssertionError("Task notification was broadcast before it was persisted.");
                    }
                    broadcasts.incrementAndGet();
                } catch (java.sql.SQLException exception) {
                    throw new IllegalStateException(exception);
                }
            }

            @Override
            public void show(StudyFlowNotification notification, DisplayOptions options) {
            }

            @Override
            public void showSummary(List<StudyFlowNotification> notifications, DisplayOptions options) {
            }

            @Override
            public boolean isAcknowledged(UUID notificationId) {
                return false;
            }
        });

        NotificationService firstNotificationService = new NotificationService(notificationRepository);
        TaskService firstTaskService = new TaskService(dispatcher, new TaskNotificationCreator(),
                taskRepository, firstNotificationService);
        LocalDateTime dueDate = LocalDateTime.now().plusHours(2);
        StudyFlowNotification.Type expectedType = dueDate.toLocalDate().equals(LocalDateTime.now().toLocalDate())
                ? StudyFlowNotification.Type.DUE_TODAY
                : StudyFlowNotification.Type.UPCOMING_DEADLINE;
        firstTaskService.addTask(new Task(taskId, "Notification persistence check", "Temporary check",
                dueDate, Task.Status.PENDING));
        if (broadcasts.get() != 1) {
            throw new AssertionError("Expected one task notification broadcast, got " + broadcasts.get()
                    + "; event rows=" + notificationRepository.getAllNotifications().stream()
                    .filter(item -> item.getSourceId().equals(taskId)).count());
        }

        NotificationService restoredNotificationService = new NotificationService(notificationRepository);
        TaskService restoredTaskService = new TaskService(dispatcher, new TaskNotificationCreator(),
                taskRepository, restoredNotificationService);
        restoredTaskService.checkTaskNotifications();
        if (broadcasts.get() != 1) {
            throw new AssertionError("Task notification was broadcast again after a service restart.");
        }
        long savedEvents = notificationRepository.getAllNotifications().stream()
                .filter(item -> item.getSourceId().equals(taskId)
                        && item.getSource() == StudyFlowNotification.Source.TASK
                        && item.getType() == expectedType)
                .count();
        if (savedEvents != 1) {
            throw new AssertionError("Task notification was duplicated after restart.");
        }
        System.out.println("SUCCESS: task notification saved before broadcast and suppressed after restart.");
    }

    private static void verifyReminderNotificationPersistenceAndRestartDeduplication(
            NotificationRepository notificationRepository, ReminderRepository reminderRepository) throws Exception {
        AtomicInteger broadcasts = new AtomicInteger();
        NotificationManager dispatcher = new NotificationManager(new NormalNotificationStrategy(),
                new NotificationPresenter() {
            @Override
            public void record(StudyFlowNotification notification) {
                try {
                    if (notificationRepository.getNotificationById(notification.getId()).isEmpty()) {
                        throw new AssertionError("Reminder notification was broadcast before it was persisted.");
                    }
                    broadcasts.incrementAndGet();
                } catch (java.sql.SQLException exception) {
                    throw new IllegalStateException(exception);
                }
            }

            @Override
            public void show(StudyFlowNotification notification, DisplayOptions options) {
            }

            @Override
            public void showSummary(List<StudyFlowNotification> notifications, DisplayOptions options) {
            }

            @Override
            public boolean isAcknowledged(UUID notificationId) {
                return false;
            }
        });

        NotificationService notificationService = new NotificationService(notificationRepository);
        ReminderService service = new ReminderService(dispatcher, new ReminderNotificationCreator(),
                reminderRepository, notificationService);
        Reminder dueReminder = new Reminder(reminderId, "Reminder persistence check",
                LocalDateTime.now().minusMinutes(1), false, false);
        service.addReminder(dueReminder);
        service.checkDueReminders();
        if (broadcasts.get() != 1) {
            throw new AssertionError("Expected one reminder notification broadcast.");
        }
        if (!reminderRepository.getReminderById(reminderId).orElseThrow().isTriggered()) {
            throw new AssertionError("Reminder triggered state was not persisted.");
        }

        NotificationService restartedNotificationService = new NotificationService(notificationRepository);
        ReminderService restartedReminderService = new ReminderService(dispatcher,
                new ReminderNotificationCreator(), reminderRepository, restartedNotificationService);
        restartedReminderService.checkDueReminders();
        long savedEvents = notificationRepository.getAllNotifications().stream()
                .filter(item -> item.getSourceId().equals(reminderId)
                        && item.getSource() == StudyFlowNotification.Source.REMINDER
                        && item.getType() == StudyFlowNotification.Type.REMINDER_DUE)
                .count();
        if (savedEvents != 1 || broadcasts.get() != 1) {
            throw new AssertionError("Reminder notification was duplicated after restart.");
        }
        System.out.println("SUCCESS: reminder notification persisted and did not repeat after restart.");
    }

    private static StudyFlowNotification notification(UUID taskId, StudyFlowNotification.Type type) {
        return new StudyFlowNotification(UUID.randomUUID(), taskId, "Multiple type task",
                StudyFlowNotification.Source.TASK, type, "Temporary integration check",
                LocalDateTime.now(), false);
    }

    @Override
    public void start(Stage stage) {
        NotificationCenterController controller = new NotificationCenterController();
        StudyFlowNotification restored = notification(UUID.randomUUID(),
                StudyFlowNotification.Type.DUE_TODAY);
        restored.markRead();
        try {
            controller.restoreHistory(List.of(restored, restored));

            Field popupField = NotificationCenterController.class.getDeclaredField("temporaryPopup");
            popupField.setAccessible(true);
            javafx.stage.Popup popup = (javafx.stage.Popup) popupField.get(controller);
            if (popup.isShowing()) {
                throw new AssertionError("Restored notification showed a temporary popup.");
            }

            Field historyField = NotificationCenterController.class.getDeclaredField("history");
            historyField.setAccessible(true);
            if (((List<?>) historyField.get(controller)).size() != 1) {
                throw new AssertionError("Restoring the same notification twice duplicated it in history.");
            }

            Field badgeField = NotificationCenterController.class.getDeclaredField("unreadBadge");
            badgeField.setAccessible(true);
            javafx.scene.control.Label badge = (javafx.scene.control.Label) badgeField.get(controller);
            if (!"0".equals(badge.getText())) {
                throw new AssertionError("Restored read status was not reflected in the unread badge.");
            }
            System.out.println("SUCCESS: restored history is deduplicated, read state is reflected, and no popup appears.");
        } catch (Throwable failure) {
            uiFailure = failure;
        } finally {
            controller.close();
            Platform.exit();
        }
    }
}
