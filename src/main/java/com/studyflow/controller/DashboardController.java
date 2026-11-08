
package com.studyflow.controller;

import com.studyflow.model.Reminder;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.control.ListView;
import javafx.scene.control.Label;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class DashboardController {

    private final ObservableList<String> reminderItems;
    private final Label upcomingReminderCount;
    private final Set<UUID> displayedReminders = new HashSet<>();
    private int upcomingCount;
    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    public DashboardController(ListView<String> reminderList, Label upcomingReminderCount) {
        this.reminderItems = reminderList.getItems();
        this.upcomingReminderCount = upcomingReminderCount;
    }

    /** Shows a newly scheduled reminder without publishing a due-reminder event. */
    public void displayScheduledReminder(Reminder reminder) {
        Platform.runLater(() -> {
            if (displayedReminders.add(reminder.getId())) {
                reminderItems.add(formatReminder(reminder));
                upcomingCount++;
                upcomingReminderCount.setText(Integer.toString(upcomingCount));
            }
        });
    }

    public void displayReminder(Reminder reminder) {

        Platform.runLater(() -> {

            if (displayedReminders.add(reminder.getId())) {
                reminderItems.add(formatReminder(reminder));
            }

        });
    }

    private String formatReminder(Reminder reminder) {
        return reminder.getMessage() + " | " + DISPLAY_TIME.format(reminder.getTriggerTime());
    }
}
