package com.studyflow.controller;

import com.studyflow.model.StudyFlowNotification;
import com.studyflow.patterns.strategy.DisplayOptions;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.stream.Collectors;

/** Builds the popup cards. All colors come from CSS classes (see studyflow.css). */
final class NotificationPopupFactory {

    private NotificationPopupFactory() {
    }

    static HBox singleCard(StudyFlowNotification notification, DisplayOptions options,
                           Runnable onAcknowledge) {
        Label source = new Label(notification.getSource().getLabel());
        styleSource(source, notification);
        Label title = new Label(notification.getSourceTitle());
        title.getStyleClass().add("popup-title");
        Label message = new Label(notification.getMessage());
        message.getStyleClass().add("popup-message");
        message.setWrapText(true);
        Button acknowledge = actionButton("Got it", onAcknowledge);
        HBox card = assemble(iconFor(notification.getType()), new VBox(3, source, title, message),
                options, acknowledge);
        card.setOnMouseClicked(event -> onAcknowledge.run());
        return card;
    }

    static HBox summaryCard(List<StudyFlowNotification> notifications, DisplayOptions options,
                            Runnable onView, Runnable onDismiss) {
        Label title = new Label(notifications.size() + " new notifications");
        title.getStyleClass().add("popup-title");
        String preview = notifications.stream().limit(3)
                .map(StudyFlowNotification::getSourceTitle)
                .collect(Collectors.joining(", "));
        if (notifications.size() > 3) {
            preview += "…";
        }
        Label message = new Label(preview);
        message.getStyleClass().add("popup-message");
        message.setWrapText(true);
        HBox actions = new HBox(6, actionButton("View", onView), actionButton("Dismiss", onDismiss));
        return assemble("\uD83D\uDDC2", new VBox(4, title, message, actions), options);
    }

    private static HBox assemble(String iconText, VBox text, DisplayOptions options, Button... extras) {
        Label icon = new Label(iconText);
        icon.getStyleClass().add("popup-icon");
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox card = new HBox(10, icon, text);
        card.getChildren().addAll(extras);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(12, 15, 12, 15));
        card.setPrefWidth(options.prominent() ? 400 : 320);
        card.setMaxWidth(card.getPrefWidth());
        card.getStyleClass().addAll("notification-popup", options.priority().styleClass());
        if (options.prominent()) {
            card.getStyleClass().add("popup-prominent");
        }
        return card;
    }

    private static Button actionButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("popup-action");
        button.setOnAction(event -> {
            event.consume();
            action.run();
        });
        return button;
    }

    static String iconFor(StudyFlowNotification.Type type) {
        return switch (type) {
            case UPCOMING_DEADLINE -> "\u25F7";
            case DUE_TODAY -> "\u23F0";
            case OVERDUE -> "\u26A0";
            case COMPLETED -> "\u2713";
            case REMINDER_DUE -> "\uD83D\uDD14";
        };
    }

    static void styleSource(Label source, StudyFlowNotification notification) {
        source.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 3 7 3 7; -fx-background-radius: 8;");
        source.getStyleClass().add(notification.getSource() == StudyFlowNotification.Source.TASK
                ? "notification-source-task" : "notification-source-reminder");
    }
}
