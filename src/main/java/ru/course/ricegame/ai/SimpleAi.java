package ru.course.ricegame.ai;

import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.AiDecision;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.service.VictoryService;

import java.util.List;

public class SimpleAi {

    public AiDecision choose(GameState state) {
        Player ai = state.ai;
        GameMap map = state.map;

        List<MapCell> targets = map.getAvailableTargets(Owner.AI);

        int requiredTerritories = VictoryService.requiredTerritory(map);
        int currentTerritories = map.countTerritories(Owner.AI);

        // 1. Если можно победить расширением — расширяемся
        for (MapCell cell : targets) {
            int required = effectiveRequired(cell, ai);

            if (ai.peasants >= required && currentTerritories + 1 >= requiredTerritories) {
                return new AiDecision(ActionType.EXPAND, cell);
            }
        }

        // 2. Если мало воды — набираем воду
        if (ai.water < GameConfig.AI_WATER_RESERVE) {
            return new AiDecision(ActionType.GATHER_WATER, null);
        }

        // 3. Если можно построить дом и есть смысл — строим
        if (canBuildHouse(ai) && ai.houses < currentTerritories) {
            return new AiDecision(ActionType.BUILD_HOUSE, null);
        }

        // 4. Иногда поливаем рис
        if (!ai.riceWatered && ai.water >= GameConfig.WATER_RICE_COST + 2) {
            return new AiDecision(ActionType.WATER_RICE, null);
        }

        // 5. Если есть доступная территория для захвата — захватываем
        MapCell bestTarget = null;
        int bestRequired = Integer.MAX_VALUE;

        for (MapCell cell : targets) {
            int required = effectiveRequired(cell, ai);

            if (required <= ai.peasants && required < bestRequired) {
                bestRequired = required;
                bestTarget = cell;
            }
        }

        if (bestTarget != null) {
            return new AiDecision(ActionType.EXPAND, bestTarget);
        }

        // 6. Иначе набираем воду
        return new AiDecision(ActionType.GATHER_WATER, null);
    }

    private int effectiveRequired(MapCell cell, Player ai) {
        int required = cell.requiredPeasants;

        if (cell.owner == Owner.PLAYER) {
            required += GameConfig.ENEMY_DEFENSE_BONUS;
        }

        return required;
    }

    private boolean canBuildHouse(Player player) {
        return player.rice >= GameConfig.BUILD_HOUSE_RICE_COST &&
                player.water >= GameConfig.BUILD_HOUSE_WATER_COST &&
                player.peasants > GameConfig.BUILD_HOUSE_PEASANT_COST;
    }
}