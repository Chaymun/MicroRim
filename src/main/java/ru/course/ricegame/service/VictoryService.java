package ru.course.ricegame.service;

import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.Owner;

public class VictoryService {

    public static int requiredTerritory(GameMap map) {
        int totalCells = map.rows * map.cols;

        return (int) Math.ceil(totalCells * GameConfig.WIN_CONTROL_RATIO);
    }

    public static GameStatus check(GameMap map) {
        int playerTerritories = map.countTerritories(Owner.PLAYER);
        int aiTerritories = map.countTerritories(Owner.AI);

        int required = requiredTerritory(map);

        if (playerTerritories >= required && aiTerritories >= required) {
            return GameStatus.DRAW;
        }

        if (playerTerritories >= required) {
            return GameStatus.PLAYER_WIN;
        }

        if (aiTerritories >= required) {
            return GameStatus.AI_WIN;
        }

        return GameStatus.RUNNING;
    }
}