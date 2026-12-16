package ru.course.ricegame.service;

import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;

import java.util.Random;

public class MapGenerator {

    public static GameState newGame(int rows, int cols, long seed) {
        Random random = new Random(seed);

        GameMap map = new GameMap(rows, cols);

        for (MapCell cell : map.getAllCells()) {
            int required = GameConfig.MIN_REQUIRED_PEASANTS +
                    random.nextInt(
                            GameConfig.MAX_REQUIRED_PEASANTS -
                            GameConfig.MIN_REQUIRED_PEASANTS + 1
                    );

            cell.requiredPeasants = required;
            cell.owner = Owner.NONE;
        }

        MapCell aiStart = map.getCell(0, 0);
        aiStart.owner = Owner.AI;
        aiStart.requiredPeasants = 0;

        MapCell playerStart = map.getCell(rows - 1, cols - 1);
        playerStart.owner = Owner.PLAYER;
        playerStart.requiredPeasants = 0;

        Player player = new Player(
                Owner.PLAYER,
                GameConfig.START_WATER,
                GameConfig.START_RICE,
                GameConfig.START_PEASANTS,
                GameConfig.START_HOUSES
        );

        Player ai = new Player(
                Owner.AI,
                GameConfig.START_WATER,
                GameConfig.START_RICE,
                GameConfig.START_PEASANTS,
                GameConfig.START_HOUSES
        );

        GameState state = new GameState();
        state.map = map;
        state.player = player;
        state.ai = ai;
        state.day = 1;
        state.status = GameStatus.RUNNING;

        StatisticsService.record(state, 0);

        return state;
    }
}