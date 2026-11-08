package com.studyflow.controller;

import com.studyflow.model.Reminder;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Updates the reminder list when the reminder observer receives an event. */
public class DashboardController {

    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    private final ObservableList<String> reminderItems;
    private final Label upcomingReminderCount;
    private final Set<UUID> displayedReminders = new HashSet<>();
    private final Set<UUID> upcomingReminders = new HashSet<>();
    private final Map<UUID, Integer> reminderRowIndexes = new HashMap<>();

    public DashboardController(ListView<String> reminderList, Label upcomingReminderCount) {
        this.reminderItems = reminderList.getItems();
        this.upcomingReminderCount = upcomingReminderCount;
    }

    public void displayScheduledReminder(Reminder reminder) {
        Platform.runLater(() -> {
            if (displayedReminders.add(reminder.getId())) {
                reminderRowIndexes.put(reminder.getId(), reminderItems.size());
                reminderItems.add(formatReminder(reminder));
                if (upcomingReminders.add(reminder.getId())) {
                    updateUpcomingCount();
                }
            }
        });
    }

    public void displayReminder(Reminder reminder) {
        Platform.runLater(() -> {
            if (displayedReminders.add(reminder.getId())) {
                reminderRowIndexes.put(reminder.getId(), reminderItems.size());
                reminderItems.add(formatReminder(reminder));
            }
            Integer rowIndex = reminderRowIndexes.get(reminder.getId());
            if (rowIndex != null && rowIndex < reminderItems.size()) {
                reminderItems.set(rowIndex, formatReminder(reminder) + " (Due)");
            }
            if (upcomingReminders.remove(reminder.getId())) {
                updateUpcomingCount();
            }
        });
    }

    private void updateUpcomingCount() {
        upcomingReminderCount.setText(Integer.toString(upcomingReminders.size()));
    }

    private String formatReminder(Reminder reminder) {
        return reminder.getMessage() + " | " + DISPLAY_TIME.format(reminder.getTriggerTime());
    }
}
