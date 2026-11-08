
package com.studyflow.controller;

import com.studyflow.model.Reminder;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.control.ListView;

public class DashboardController {

    private final ObservableList<String> reminderItems;

    public DashboardController(ListView<String> reminderList) {
        this.reminderItems = reminderList.getItems();
    }

    public void displayReminder(Reminder reminder) {

        Platform.runLater(() -> {

            String message = reminder.getMessage()
                    + " | " + reminder.getTriggerTime();

            reminderItems.add(message);

        });
    }
}
