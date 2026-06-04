package org.example;

import javafx.application.Application;
import javafx.stage.Stage;

public class Launcher extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("Лабораторная работа №4. Вариант №5");
        stage.setMinWidth(1200.0);
        stage.setMinHeight(800.0);

        MainView mainView = new MainView();

        mainView.start(stage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}