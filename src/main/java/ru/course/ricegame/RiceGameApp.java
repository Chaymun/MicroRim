package ru.course.ricegame;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.course.ricegame.ui.GameController;

public class RiceGameApp extends Application {

    @Override
    public void start(Stage stage) {
        GameController controller = new GameController();

        Scene scene = new Scene(controller.getRoot(), 1280, 800);

        stage.setTitle("Пошаговая игра: вода и рис");
        stage.setScene(scene);
        stage.show();
    }
}