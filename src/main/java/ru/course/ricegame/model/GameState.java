package ru.course.ricegame.model;

/**
 * Полное состояние партии: день, сложность, статус, карта и обе стороны.
 */
public class GameState {

    public int day = 1;

    public Difficulty difficulty = Difficulty.EASY;

    public GameStatus status = GameStatus.RUNNING;

    public GameMap map;

    public Player player;
    public Player ai;

    public String lastEvent = "";

    /**
     * Проверяет, продолжается ли партия.
     *
     * @return true, если статус RUNNING
     */
    public boolean isRunning() {
        return status == GameStatus.RUNNING;
    }
}
