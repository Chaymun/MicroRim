package ru.course.ricegame.model;

public class GameState {

    public int day = 1;

    public GameStatus status = GameStatus.RUNNING;

    public GameMap map;

    public Player player;
    public Player ai;

    public String lastEvent = "";

    public boolean isRunning() {
        return status == GameStatus.RUNNING;
    }
}