package com.studyflow.controller;

import com.studyflow.model.StudyFlowNotification;
import com.studyflow.service.StudyFlowFacade;
import javafx.animation.PauseTransition;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class NotificationCenterController {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("MMM d 'at' h:mm a");
    private final List<StudyFlowNotification> history = new ArrayList<>();
    private final Set<UUID> notificationIds = new HashSet<>();
    private final ObservableList<StudyFlowNotification> visibleItems = FXCollections.observableArrayList();
    private final Button bellButton = new Button("\uD83D\uDD14");
    private final Label unreadBadge = new Label("0");
    private final StackPane bellNode;
    private final Popup dropdown = new Popup();
    private final Popup temporaryPopup = new Popup();
    private final VBox dropdownContent;
    private final ListView<StudyFlowNotification> notificationList = new ListView<>(visibleItems);
    private final Label dropdownSummary = new Label();
    private final Button seeAllButton = new Button("See all notifications");
    private final PauseTransition temporaryTimer = new PauseTransition(Duration.seconds(3.85));
    private final PauseTransition dropdownHideDelay = new PauseTransition(Duration.millis(180));
    private final FadeTransition dropdownFade = new FadeTransition(Duration.millis(140));
    private final FadeTransition temporaryFadeIn = new FadeTransition(Duration.millis(130));
    private FadeTransition temporaryFadeOut;
    private boolean showingAll;
    private final StudyFlowFacade studyFlowFacade;

    public NotificationCenterController() {
        this(null);
    }

    public NotificationCenterController(StudyFlowFacade studyFlowFacade) {
        this.studyFlowFacade = studyFlowFacade;
        Label bellIcon = new Label("\uD83D\uDD14");
        bellIcon.setStyle("-fx-font-size: 22px; -fx-text-fill: #17243A;");
        bellButton.setText("");
        bellButton.setGraphic(bellIcon);
        bellButton.getStyleClass().add("notification-bell");

        unreadBadge.getStyleClass().add("notification-badge");
        unreadBadge.setStyle("-fx-text-fill: white; -fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 2 5 2 5;");
        unreadBadge.setVisible(false);
        unreadBadge.setMouseTransparent(true);
        bellNode = new StackPane(bellButton, unreadBadge);
        StackPane.setAlignment(unreadBadge, Pos.TOP_RIGHT);
        unreadBadge.setTranslateX(-1);
        unreadBadge.setTranslateY(1);

        dropdownContent = createDropdown();
        dropdown.getContent().add(dropdownContent);
        dropdown.setAutoHide(false);
        dropdown.setHideOnEscape(true);
        dropdownContent.setOnMouseEntered(event -> {
            dropdownHideDelay.stop();
            if (dropdown.isShowing() && dropdownContent.getOpacity() < 1) {
                showDropdown();
            }
        });
        dropdownContent.setOnMouseExited(event -> scheduleDropdownHide());
        bellButton.setOnMouseEntered(event -> {
            dropdownHideDelay.stop();
            showDropdown();
        });
        bellButton.setOnMouseExited(event -> scheduleDropdownHide());
        bellButton.setOnAction(event -> showDropdown());
        dropdownFade.setNode(dropdownContent);
        dropdownFade.setToValue(1);
        temporaryTimer.setOnFinished(event -> fadeOutTemporaryPopup());
        dropdownHideDelay.setOnFinished(event -> {
            if (!bellButton.isHover() && !dropdownContent.isHover()) {
                fadeOutDropdown();
            }
        });
        notificationList.setCellFactory(list -> new NotificationCell());
        refreshList();
    }

    public Node getBellNode() {
        return bellNode;
    }

    /** Adds persisted history without treating restored notifications as new events. */
    public void restoreHistory(List<StudyFlowNotification> restoredNotifications) {
        for (StudyFlowNotification notification : restoredNotifications) {
            if (notification != null && notificationIds.add(notification.getId())) {
                history.add(notification);
            }
        }
        updateUnreadBadge();
        refreshList();
    }

    public void receive(StudyFlowNotification notification) {
        Platform.runLater(() -> {
            if (notification == null || !notificationIds.add(notification.getId())) {
                return;
            }
            history.add(0, notification);
            updateUnreadBadge();
            refreshList();
            showTemporaryPopup(notification);
            if (dropdown.isShowing()) {
                repositionDropdown();
            }
        });
    }

    private VBox createDropdown() {
        Label title = new Label("Notifications");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #17243A;");
        dropdownSummary.setStyle("-fx-font-size: 11px; -fx-text-fill: #718096;");
        Button markAllRead = new Button("Mark all as read");
        markAllRead.setStyle(linkStyle());
        markAllRead.setOnAction(event -> {
            if (studyFlowFacade != null) {
                studyFlowFacade.markAllNotificationsAsRead();
            }
            history.forEach(StudyFlowNotification::markRead);
            updateUnreadBadge();
            refreshList();
        });
        HBox header = new HBox(8, title, dropdownSummary, markAllRead);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(dropdownSummary, Priority.ALWAYS);
        notificationList.setPrefHeight(330);
        notificationList.setMinHeight(220);
        notificationList.setPlaceholder(new Label("No notifications yet."));
        notificationList.setStyle("-fx-background-insets: 0; -fx-padding: 0;");
        seeAllButton.setStyle(linkStyle());
        seeAllButton.setOnAction(event -> {
            showingAll = !showingAll;
            seeAllButton.setText(showingAll ? "Show recent notifications" : "See all notifications");
            refreshList();
        });
        HBox footer = new HBox(seeAllButton);
        footer.setAlignment(Pos.CENTER_RIGHT);
        VBox panel = new VBox(10, header, notificationList, footer);
        panel.setPadding(new Insets(14));
        panel.setPrefWidth(390);
        panel.getStyleClass().add("notification-panel");
        panel.setEffect(new DropShadow(16, Color.rgb(23, 36, 58, 0.20)));
        return panel;
    }

    private void showDropdown() {
        if (bellButton.getScene() == null || bellButton.getScene().getWindow() == null) {
            return;
        }
        if (!dropdown.isShowing()) {
            dropdownContent.setOpacity(0);
            dropdown.show(bellButton.getScene().getWindow());
        }
        repositionDropdown();
        dropdownFade.stop();
        dropdownFade.setFromValue(dropdownContent.getOpacity());
        dropdownFade.setToValue(1);
        dropdownFade.playFromStart();
    }

    private void fadeOutDropdown() {
        dropdownFade.stop();
        dropdownFade.setFromValue(dropdownContent.getOpacity());
        dropdownFade.setToValue(0);
        dropdownFade.setOnFinished(event -> {
            if (!bellButton.isHover() && !dropdownContent.isHover()) {
                dropdown.hide();
            }
        });
        dropdownFade.playFromStart();
    }

    private void repositionDropdown() {
        if (bellButton.getScene() == null || bellButton.getScene().getWindow() == null) {
            return;
        }
        Bounds bounds = bellButton.localToScreen(bellButton.getBoundsInLocal());
        if (bounds == null) {
            return;
        }
        dropdown.setX(bounds.getMaxX() - dropdownContent.getPrefWidth());
        dropdown.setY(bounds.getMaxY() + 6);
    }

    private void scheduleDropdownHide() {
        dropdownHideDelay.playFromStart();
    }

    private void showTemporaryPopup(StudyFlowNotification notification) {
        temporaryTimer.stop();
        temporaryFadeIn.stop();
        if (temporaryFadeOut != null) {
            temporaryFadeOut.stop();
        }
        temporaryPopup.hide();
        Label icon = new Label(iconFor(notification.getType()));
        icon.setStyle("-fx-font-size: 18px;");
        Label sourceLabel = new Label(notification.getSource().getLabel());
        styleSource(sourceLabel, notification);
        Label taskTitle = new Label(notification.getSourceTitle());
        taskTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #17243A;");
        Label message = new Label(notification.getMessage());
        message.setStyle("-fx-font-size: 12px; -fx-text-fill: #4A5568;");
        VBox text = new VBox(3, sourceLabel, taskTitle, message);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox card = new HBox(10, icon, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(12, 15, 12, 15));
        card.setPrefWidth(320);
        card.getStyleClass().add("notification-popup");
        card.setEffect(new DropShadow(14, Color.rgb(23, 36, 58, 0.22)));
        card.setOpacity(0);
        temporaryPopup.getContent().setAll(card);

        Window owner = bellButton.getScene() == null ? null : bellButton.getScene().getWindow();
        Bounds bounds = bellButton.localToScreen(bellButton.getBoundsInLocal());
        if (owner != null && bounds != null) {
            temporaryPopup.show(owner, bounds.getMaxX() - 328, bounds.getMaxY() + 6);
            temporaryFadeIn.setNode(card);
            temporaryFadeIn.setFromValue(0);
            temporaryFadeIn.setToValue(1);
            temporaryFadeIn.playFromStart();
            temporaryTimer.playFromStart();
        }
    }

    private void fadeOutTemporaryPopup() {
        Node popupNode = temporaryPopup.getContent().isEmpty() ? null : temporaryPopup.getContent().get(0);
        if (popupNode == null || !temporaryPopup.isShowing()) {
            temporaryPopup.hide();
            return;
        }
        temporaryFadeOut = new FadeTransition(Duration.millis(160), popupNode);
        temporaryFadeOut.setFromValue(popupNode.getOpacity());
        temporaryFadeOut.setToValue(0);
        temporaryFadeOut.setOnFinished(event -> temporaryPopup.hide());
        temporaryFadeOut.play();
    }

    private void updateUnreadBadge() {
        long unreadCount = history.stream().filter(notification -> !notification.isRead()).count();
        unreadBadge.setText(unreadCount > 99 ? "99+" : Long.toString(unreadCount));
        unreadBadge.setVisible(unreadCount > 0);
        dropdownSummary.setText(unreadCount + " unread");
    }

    private void refreshList() {
        int count = showingAll ? history.size() : Math.min(5, history.size());
        visibleItems.setAll(history.subList(0, count));
        notificationList.refresh();
    }

    private void markRead(StudyFlowNotification notification) {
        if (studyFlowFacade != null
                && !studyFlowFacade.markNotificationAsRead(notification.getId())) {
            return;
        }
        notification.markRead();
        updateUnreadBadge();
        refreshList();
    }

    private static String iconFor(StudyFlowNotification.Type type) {
        return switch (type) {
            case UPCOMING_DEADLINE -> "\u25F7";
            case DUE_TODAY -> "\u23F0";
            case OVERDUE -> "\u26A0";
            case COMPLETED -> "\u2713";
            case REMINDER_DUE -> "\uD83D\uDD14";
        };
    }

    private static String linkStyle() {
        return "-fx-background-color: transparent; -fx-text-fill: #3457D5; " +
                "-fx-font-size: 11px; -fx-cursor: hand;";
    }

    private static void styleSource(Label source, StudyFlowNotification notification) {
        source.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 3 7 3 7; -fx-background-radius: 8;");
        source.getStyleClass().add(notification.getSource() == StudyFlowNotification.Source.TASK
                ? "notification-source-task" : "notification-source-reminder");
    }

    public void close() {
        temporaryTimer.stop();
        dropdownHideDelay.stop();
        dropdownFade.stop();
        temporaryFadeIn.stop();
        if (temporaryFadeOut != null) {
            temporaryFadeOut.stop();
        }
        temporaryPopup.hide();
        dropdown.hide();
    }

    private final class NotificationCell extends ListCell<StudyFlowNotification> {
        @Override
        protected void updateItem(StudyFlowNotification notification, boolean empty) {
            super.updateItem(notification, empty);
            if (empty || notification == null) {
                setGraphic(null);
                setText(null);
                setStyle("");
                return;
            }
            Label icon = new Label(iconFor(notification.getType()));
            icon.setStyle("-fx-font-size: 16px;");
            Label source = new Label(notification.getSource().getLabel());
            styleSource(source, notification);
            Label taskTitle = new Label(notification.getSourceTitle());
            taskTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #17243A;");
            Label message = new Label(notification.getMessage());
            message.setWrapText(true);
            message.setStyle("-fx-font-size: 11px; -fx-text-fill: #4A5568;");
            Label timestamp = new Label(TIME_FORMAT.format(notification.getTimestamp()));
            timestamp.setStyle("-fx-font-size: 10px; -fx-text-fill: #718096;");
            Label readStatus = new Label(notification.isRead() ? "Read" : "Unread");
            readStatus.setStyle(notification.isRead()
                    ? "-fx-font-size: 10px; -fx-text-fill: #718096;"
                    : "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #3457D5;");
            VBox detail = new VBox(3, source, taskTitle, message, timestamp);
            HBox.setHgrow(detail, Priority.ALWAYS);
            HBox row = new HBox(9, icon, detail, readStatus);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(8));
            setGraphic(row);
            setText(null);
            getStyleClass().remove("notification-row-unread");
            if (!notification.isRead()) {
                getStyleClass().add("notification-row-unread");
            }
            setOnMouseClicked(event -> markRead(notification));
        }
    }
}
