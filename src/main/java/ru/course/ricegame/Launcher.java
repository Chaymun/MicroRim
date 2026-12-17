package ru.course.ricegame;

import javafx.application.Application;

/**
 * Консольная точка входа: запускает JavaFX-приложение из fat-jar без модульных ограничений.
 */
public class Launcher {

    /**
     * Запускает JavaFX-приложение MicroRim.
     *
     * @param args аргументы командной строки (передаются JavaFX)
     */
    public static void main(String[] args) {
        Application.launch(RiceGameApp.class, args);
    }
}
