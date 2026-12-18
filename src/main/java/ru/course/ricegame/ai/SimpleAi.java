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
import java.util.Objects;
import java.util.function.Supplier;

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
     * Каждый приоритет вынесен в отдельный метод; первый ненулевой результат побеждает.
     *
     * @param state состояние партии
     * @return решение компьютера
     */
    private AiDecision decide(GameState state) {
        Player ai = state.ai;
        GameMap map = state.map;

        List<MapCell> targets = map.getAvailableTargets(Owner.AI);
        int currentTerritories = map.countTerritories(Owner.AI);

        List<Supplier<AiDecision>> priorities = List.of(
                () -> winningMove(ai, targets, map, currentTerritories),
                () -> attackMove(state, ai, targets),
                () -> houseMove(ai, map, currentTerritories),
                // Захват важнее полива: иначе AI бесконечно копит рис на пересыхающих полях
                () -> expandMove(ai, targets),
                () -> waterReserveMove(ai),
                () -> fortMove(ai, map),
                () -> wateringMove(ai, map),
                () -> spareWaterMove(ai));

        return priorities.stream()
                .map(Supplier::get)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseGet(() -> new AiDecision(ActionType.SKIP, null));
    }

    /**
     * Победный захват: доступная клетка, дающая нужное для победы число территорий.
     *
     * @param ai                сторона компьютера
     * @param targets           доступные цели
     * @param map               игровое поле
     * @param currentTerritories текущее число территорий компьютера
     * @return решение о победном захвате или null
     */
    private AiDecision winningMove(Player ai, List<MapCell> targets, GameMap map, int currentTerritories) {
        int requiredTerritories = VictoryService.requiredTerritory(map);

        MapCell winning = targets.stream()
                .filter(cell -> ai.peasants >= effectiveRequired(cell, ai))
                .filter(cell -> currentTerritories + 1 >= requiredTerritories)
                .findFirst()
                .orElse(null);

        return winning == null ? null : new AiDecision(ActionType.EXPAND, winning);
    }

    /**
     * Агрессивная атака на клетки игрока, если уровень сложности её разрешает.
     *
     * @param state   состояние партии
     * @param ai      сторона компьютера
     * @param targets доступные цели
     * @return решение об атаке или null
     */
    private AiDecision attackMove(GameState state, Player ai, List<MapCell> targets) {
        if (!state.difficulty.aggressiveAi) {
            return null;
        }

        MapCell attack = bestAttackTarget(ai, targets);

        return attack == null ? null : new AiDecision(ActionType.EXPAND, attack);
    }

    /**
     * Постройка дома, когда ресурсов хватает и домов ещё мало относительно территорий.
     *
     * @param ai                сторона компьютера
     * @param map               игровое поле
     * @param currentTerritories текущее число территорий компьютера
     * @return решение о постройке дома или null
     */
    private AiDecision houseMove(Player ai, GameMap map, int currentTerritories) {
        if (!canBuildHouse(ai) || ai.houses * 2 >= currentTerritories) {
            return null;
        }

        MapCell houseCell = bestCellForHouse(ai, map);

        return houseCell == null ? null : new AiDecision(ActionType.BUILD_HOUSE, houseCell);
    }

    /**
     * Дешёвый захват свободной клетки, когда по карману и крестьяне, и рис.
     *
     * @param ai      сторона компьютера
     * @param targets доступные цели
     * @return решение о захвате или null
     */
    private AiDecision expandMove(Player ai, List<MapCell> targets) {
        MapCell cheapest = bestExpandTarget(ai, targets);

        return cheapest == null ? null : new AiDecision(ActionType.EXPAND, cheapest);
    }

    /**
     * Набор воды при критически низком запасе.
     *
     * @param ai сторона компьютера
     * @return решение о наборе воды или null
     */
    private AiDecision waterReserveMove(Player ai) {
        if (ai.water >= GameConfig.AI_WATER_RESERVE) {
            return null;
        }

        return new AiDecision(ActionType.GATHER_WATER, null);
    }

    /**
     * Укрепление пограничной клетки при двойном запасе ресурсов на неё.
     *
     * @param ai  сторона компьютера
     * @param map игровое поле
     * @return решение об укреплении или null
     */
    private AiDecision fortMove(Player ai, GameMap map) {
        if (ai.rice < 2 * GameConfig.FORT_RICE_COST || ai.water < 2 * GameConfig.FORT_WATER_COST) {
            return null;
        }

        MapCell fortCell = bestCellForFort(ai, map);

        return fortCell == null ? null : new AiDecision(ActionType.BUILD_FORT, fortCell);
    }

    /**
     * Полив своего поля, пока рис не у лимита и хватает воды.
     *
     * @param ai  сторона компьютера
     * @param map игровое поле
     * @return решение о поливе или null
     */
    private AiDecision wateringMove(Player ai, GameMap map) {
        if (ai.rice >= GameConfig.BAR_MAX_RICE || ai.water < GameConfig.WATER_RICE_COST + 2) {
            return null;
        }

        MapCell waterCell = bestCellForWatering(ai, map);

        return waterCell == null ? null : new AiDecision(ActionType.WATER_RICE, waterCell);
    }

    /**
     * Добор воды до лимита, когда более приоритетных действий нет.
     *
     * @param ai сторона компьютера
     * @return решение о наборе воды или null
     */
    private AiDecision spareWaterMove(Player ai) {
        if (ai.water >= GameConfig.BAR_MAX_WATER) {
            return null;
        }

        return new AiDecision(ActionType.GATHER_WATER, null);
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
