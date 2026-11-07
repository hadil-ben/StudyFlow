package com.studyflow;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {

        Label welcomeLabel = new Label("Welcome to StudyFlow!");

        welcomeLabel.setStyle("-fx-font-size: 32px; -fx-font-weight: bold;");

        StackPane root = new StackPane(welcomeLabel);

        Scene scene = new Scene(root, 1000, 650);

        primaryStage.setTitle("StudyFlow");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
