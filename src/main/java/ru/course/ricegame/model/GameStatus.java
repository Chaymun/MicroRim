package ru.course.ricegame.model;

/**
 * Состояние партии: игра идёт, победа одной из сторон или ничья.
 */
public enum GameStatus {
    RUNNING,
    PLAYER_WIN,
    AI_WIN,
    DRAW
}
