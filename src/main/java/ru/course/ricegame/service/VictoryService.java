package ru.course.ricegame.service;

import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.Owner;

/**
 * Проверка условий победы: контроль половины поля или полное уничтожение противника.
 */
public class VictoryService {

    /**
     * Сколько территорий нужно для победы контролем половины поля.
     *
     * @param map игровое поле
     * @return порог территорий (округление вверх)
     */
    public static int requiredTerritory(GameMap map) {
        int totalCells = map.rows * map.cols;

        return (int) Math.ceil(totalCells * GameConfig.WIN_CONTROL_RATIO);
    }

    /**
     * Определяет статус партии по текущему контролю территорий.
     *
     * @param map игровое поле
     * @return статус: игра, победа стороны или ничья
     */
    public static GameStatus check(GameMap map) {
        int playerTerritories = map.countTerritories(Owner.PLAYER);
        int aiTerritories = map.countTerritories(Owner.AI);

        int required = requiredTerritory(map);

        if (playerTerritories >= required && aiTerritories >= required) {
            return GameStatus.DRAW;
        }

        if (aiTerritories == 0 && playerTerritories > 0) {
            return GameStatus.PLAYER_WIN;
        }

        if (playerTerritories == 0 && aiTerritories > 0) {
            return GameStatus.AI_WIN;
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
