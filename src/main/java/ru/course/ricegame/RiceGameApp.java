package ru.course.ricegame;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.ui.Dialogs;
import ru.course.ricegame.ui.GameController;

/**
 * JavaFX-приложение MicroRim: создаёт сцену, подключает тёмную тему и перехватывает сбои.
 */
public class RiceGameApp extends Application {

    private static final Logger LOG = LogManager.getLogger(RiceGameApp.class);

    /**
     * Точка входа JavaFX: контроллер, сцена, тема и глобальный обработчик исключений.
     *
     * @param stage главное окно приложения
     */
    @Override
    public void start(Stage stage) {
        LOG.info("Запуск MicroRim");

        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            LOG.error("Необработанное исключение в потоке {}", thread.getName(), error);
            Platform.runLater(() ->
                    Dialogs.showError(null, "Внутренняя ошибка: " + error.getMessage()));
        });

        GameController controller = new GameController();

        Scene scene = new Scene(controller.getRoot(), 1280, 800);
        scene.getStylesheets().add(Dialogs.stylesheet());

        stage.setTitle("MicroRim: вода и рис");
        stage.setScene(scene);
        stage.show();
    }
}
