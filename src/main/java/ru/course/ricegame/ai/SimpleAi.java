package ru.course.ricegame.ai;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.AiDecision;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.service.EconomyService;
import ru.course.ricegame.service.VictoryService;

import java.util.Comparator;
import java.util.List;

/**
 * Простой AI компьютера: приоритеты победы, атаки, экономики и обороны.
 */
public class SimpleAi {

    private static final Logger LOG = LogManager.getLogger(SimpleAi.class);

    /**
     * Выбирает действие компьютера на текущий ход.
     *
     * @param state состояние партии
     * @return решение компьютера
     */
    public AiDecision choose(GameState state) {
        AiDecision decision = decide(state);
        LOG.debug("Решение компьютера: {} по клетке {}", decision.action,
                decision.target == null ? "-" : decision.target.row + ":" + decision.target.col);
        return decision;
    }

    /**
     * Дерево приоритетов: победа, атака, дом, захват, вода, укрепление, полив, запас хода.
     *
     * @param state состояние партии
     * @return решение компьютера
     */
    private AiDecision decide(GameState state) {
        Player ai = state.ai;
        GameMap map = state.map;

        List<MapCell> targets = map.getAvailableTargets(Owner.AI);
        int requiredTerritories = VictoryService.requiredTerritory(map);
        int currentTerritories = map.countTerritories(Owner.AI);

        MapCell winning = targets.stream()
                .filter(cell -> ai.peasants >= effectiveRequired(cell, ai))
                .filter(cell -> currentTerritories + 1 >= requiredTerritories)
                .findFirst()
                .orElse(null);

        if (winning != null) {
            return new AiDecision(ActionType.EXPAND, winning);
        }

        if (state.difficulty.aggressiveAi) {
            MapCell attack = bestAttackTarget(ai, targets);

            if (attack != null) {
                return new AiDecision(ActionType.EXPAND, attack);
            }
        }

        if (canBuildHouse(ai) && ai.houses * 2 < currentTerritories) {
            MapCell houseCell = bestCellForHouse(ai, map);

            if (houseCell != null) {
                return new AiDecision(ActionType.BUILD_HOUSE, houseCell);
            }
        }

        // Захват важнее полива: иначе AI бесконечно копит рис на пересыхающих полях
        MapCell cheapest = bestExpandTarget(ai, targets);

        if (cheapest != null) {
            return new AiDecision(ActionType.EXPAND, cheapest);
        }

        if (ai.water < GameConfig.AI_WATER_RESERVE) {
            return new AiDecision(ActionType.GATHER_WATER, null);
        }

        if (ai.rice >= 2 * GameConfig.FORT_RICE_COST && ai.water >= 2 * GameConfig.FORT_WATER_COST) {
            MapCell fortCell = bestCellForFort(ai, map);

            if (fortCell != null) {
                return new AiDecision(ActionType.BUILD_FORT, fortCell);
            }
        }

        if (ai.rice < GameConfig.BAR_MAX_RICE && ai.water >= GameConfig.WATER_RICE_COST + 2) {
            MapCell waterCell = bestCellForWatering(ai, map);

            if (waterCell != null) {
                return new AiDecision(ActionType.WATER_RICE, waterCell);
            }
        }

        if (ai.water < GameConfig.BAR_MAX_WATER) {
            return new AiDecision(ActionType.GATHER_WATER, null);
        }

        return new AiDecision(ActionType.SKIP, null);
    }

    /**
     * Дешёвая доступная цель захвата: хватает и крестьян, и риса.
     *
     * @param ai      сторона компьютера
     * @param targets доступные цели
     * @return клетка захвата или null
     */
    private MapCell bestExpandTarget(Player ai, List<MapCell> targets) {
        return targets.stream()
                .filter(cell -> effectiveRequired(cell, ai) <= ai.peasants)
                .filter(cell -> ai.rice >= EconomyService.captureRiceCost(effectiveRequired(cell, ai)))
                .min(Comparator.comparingInt(cell -> effectiveRequired(cell, ai)))
                .orElse(null);
    }

    /**
     * Цена захвата клетки компьютером с учётом владельца, укрепления и башни.
     *
     * @param cell целевая клетка
     * @param ai   сторона компьютера
     * @return требуемое число крестьян
     */
    private int effectiveRequired(MapCell cell, Player ai) {
        return EconomyService.captureRequiredPeasants(cell, ai.type);
    }

    /**
     * Лучшая цель атаки: доступная по ресурсам, приоритет — клетки игрока.
     *
     * @param ai      сторона компьютера
     * @param targets доступные цели
     * @return клетка атаки или null
     */
    private MapCell bestAttackTarget(Player ai, List<MapCell> targets) {
        return targets.stream()
                .filter(cell -> ai.peasants >= effectiveRequired(cell, ai))
                .filter(cell -> ai.rice >= EconomyService.captureRiceCost(effectiveRequired(cell, ai)))
                .min(Comparator
                        .comparing((MapCell cell) -> cell.owner != Owner.PLAYER)
                        .thenComparingInt(cell -> effectiveRequired(cell, ai)))
                .orElse(null);
    }

    /**
     * Своя клетка без дома с максимальной плодородностью под застройку.
     *
     * @param ai  сторона компьютера
     * @param map игровое поле
     * @return клетка под дом или null
     */
    private MapCell bestCellForHouse(Player ai, GameMap map) {
        return map.getAllCells().stream()
                .filter(cell -> cell.owner == ai.type && !cell.house)
                .max(Comparator.comparingInt(cell -> cell.fertility))
                .orElse(null);
    }

    /**
     * Своё неполитое поле с максимальной плодородностью.
     *
     * @param ai  сторона компьютера
     * @param map игровое поле
     * @return клетка под полив или null
     */
    private MapCell bestCellForWatering(Player ai, GameMap map) {
        return map.getAllCells().stream()
                .filter(cell -> cell.owner == ai.type && !cell.house && cell.wateredDays == 0)
                .max(Comparator.comparingInt(cell -> cell.fertility))
                .orElse(null);
    }

    /**
     * Пограничная с игроком своя клетка под укрепление: сначала дома, затем младшие уровни.
     *
     * @param ai  сторона компьютера
     * @param map игровое поле
     * @return клетка под укрепление или null
     */
    private MapCell bestCellForFort(Player ai, GameMap map) {
        return map.getAllCells().stream()
                .filter(cell -> cell.owner == ai.type && cell.fortLevel < GameConfig.FORT_MAX_LEVEL)
                .filter(cell -> map.isAdjacentToOwned(cell, Owner.PLAYER))
                .filter(cell -> ai.rice >= EconomyService.fortRiceCost(cell))
                .filter(cell -> ai.water >= EconomyService.fortWaterCost(cell))
                .min(Comparator
                        .comparing((MapCell cell) -> !cell.house)
                        .thenComparingInt(cell -> cell.fortLevel))
                .orElse(null);
    }

    /**
     * Хватает ли ресурсов на дом и остаётся ли хотя бы один крестьянин.
     *
     * @param player сторона
     * @return true, если дом по карману
     */
    private boolean canBuildHouse(Player player) {
        return player.rice >= GameConfig.BUILD_HOUSE_RICE_COST &&
                player.water >= GameConfig.BUILD_HOUSE_WATER_COST &&
                player.peasants > GameConfig.BUILD_HOUSE_PEASANT_COST;
    }
}
