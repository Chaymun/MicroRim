package ru.course.ricegame.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.ai.SimpleAi;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.ActionResult;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.AiDecision;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;

/**
 * Игровой движок: ход игрока, ход компьютера, конец дня и применение действий.
 */
public class GameEngine {

    private static final Logger LOG = LogManager.getLogger(GameEngine.class);

    private GameState state;

    private final SimpleAi ai = new SimpleAi();

    /**
     * Текущее состояние партии.
     *
     * @return состояние игры (null до первой партии)
     */
    public GameState getState() {
        return state;
    }

    /**
     * Подменяет состояние партии (загрузка из файла).
     *
     * @param state загруженное состояние
     */
    public void setState(GameState state) {
        this.state = state;
    }

    /**
     * Начинает новую партию на лёгком уровне сложности.
     */
    public void newGame() {
        newGame(Difficulty.EASY);
    }

    /**
     * Начинает новую партию на выбранном уровне сложности.
     *
     * @param difficulty уровень сложности
     */
    public void newGame(Difficulty difficulty) {
        this.state = MapGenerator.newGame(
                GameConfig.MAP_ROWS,
                GameConfig.MAP_COLS,
                System.nanoTime(),
                difficulty
        );

        LOG.info("Новая игра, сложность: {}", difficulty.displayName);
    }

    /**
     * Выполняет действие игрока, затем ход компьютера и конец дня.
     *
     * @param action выполняемое действие
     * @param target клетка-цель (null для действий без клетки)
     * @return результат действия для журнала
     */
    public ActionResult performPlayerAction(ActionType action, MapCell target) {
        if (state == null || !state.isRunning()) {
            return ActionResult.invalid("Игра уже завершена");
        }

        state.lastEvent = "";

        ActionResult result = applyAction(state.player, action, target);
        LOG.info("День {}: игрок — {} ({})", state.day, action, result.message);

        if (!result.success && !result.turnConsumed) {
            return result;
        }

        if (state.player.extraMoves > 0) {
            state.player.extraMoves--;
            result.message += " — дополнительный ход башни мага";
            return result;
        }

        doAiTurn();
        endDay();

        return result;
    }

    /**
     * Ход компьютера: основное решение и дополнительный ход башни мага.
     */
    private void doAiTurn() {
        if (!state.isRunning()) {
            return;
        }

        AiDecision decision = ai.choose(state);
        applyAiDecision(decision);

        if (state.ai.extraMoves > 0) {
            state.ai.extraMoves--;
            applyAiDecision(ai.choose(state));
        }
    }

    /**
     * Применяет решение компьютера; при отказе компьютер пропускает ход.
     *
     * @param decision решение компьютера
     */
    private void applyAiDecision(AiDecision decision) {
        ActionResult result = applyAction(state.ai, decision.action, decision.target);
        LOG.debug("Компьютер: {} — {}", decision.action, result.message);

        if (!result.success && !result.turnConsumed) {
            applyAction(state.ai, ActionType.SKIP, null);
        }
    }

    /**
     * Конец дня: экономика обеих сторон, проверка победы, статистика, бонусные ходы.
     */
    private void endDay() {
        String playerEvent = EconomyService.endDay(state.player, state.map, state.difficulty);
        String aiEvent = EconomyService.endDay(state.ai, state.map, state.difficulty);

        state.lastEvent = joinEvents(playerEvent, aiEvent);
        state.status = VictoryService.check(state.map);

        if (state.status != GameStatus.RUNNING) {
            LOG.info("Партия завершена на день {}: {}", state.day, state.status);
        }

        StatisticsService.record(state);

        if (state.day % GameConfig.MAGE_TOWER_EXTRA_MOVE_PERIOD == 0) {
            grantExtraMove(state.player, state.map);
            grantExtraMove(state.ai, state.map);
        }

        if (state.isRunning()) {
            state.day++;
        }
    }

    /**
     * Склеивает события конца дня обеих сторон в одну строку.
     *
     * @param playerEvent событие игрока
     * @param aiEvent     событие компьютера
     * @return общий текст события
     */
    private String joinEvents(String playerEvent, String aiEvent) {
        StringBuilder events = new StringBuilder();

        if (!playerEvent.isEmpty()) {
            events.append("Игрок: ").append(playerEvent).append(' ');
        }
        if (!aiEvent.isEmpty()) {
            events.append("Компьютер: ").append(aiEvent);
        }

        return events.toString().trim();
    }

    /**
     * Башня мага даёт стороне один дополнительный ход раз в три дня.
     *
     * @param player сторона
     * @param map    игровое поле
     */
    private void grantExtraMove(Player player, GameMap map) {
        boolean hasTower = map.getAllCells().stream()
                .anyMatch(cell -> cell.owner == player.type && cell.modifier == CellModifier.MAGE_TOWER);

        if (hasTower) {
            player.extraMoves = Math.min(1, player.extraMoves + 1);
        }
    }

    /**
     * Диспетчер действий стороны.
     *
     * @param player сторона
     * @param action действие
     * @param target клетка-цель
     * @return результат действия
     */
    private ActionResult applyAction(Player player, ActionType action, MapCell target) {
        return switch (action) {
            case GATHER_WATER -> gatherWater(player);
            case WATER_RICE -> waterRice(player, target);
            case BUILD_HOUSE -> buildHouse(player, target);
            case BUILD_FORT -> buildFort(player, target);
            case EXPAND -> expand(player, target);
            case SKIP -> ActionResult.ok("Ход пропущен");
        };
    }

    /**
     * Набор воды по норме уровня сложности.
     *
     * @param player сторона
     * @return результат действия
     */
    private ActionResult gatherWater(Player player) {
        int amount = state.difficulty.gatherWaterAmount;
        player.addWater(amount);

        return ActionResult.ok("Набрано " + amount + " воды");
    }

    /**
     * Полив своей клетки на срок уровня сложности.
     *
     * @param player сторона
     * @param target поливаемая клетка
     * @return результат действия
     */
    private ActionResult waterRice(Player player, MapCell target) {
        if (target == null) {
            return ActionResult.invalid("Не выбрана клетка для полива");
        }

        if (target.owner != player.type) {
            return ActionResult.invalid("Поливать можно только свои клетки");
        }

        if (!player.spendWater(GameConfig.WATER_RICE_COST)) {
            return ActionResult.invalid("Недостаточно воды для полива");
        }

        target.wateredDays = state.difficulty.wateringDays;

        return ActionResult.ok(
                "Клетка [" + target.row + ":" + target.col + "] полита на " +
                        state.difficulty.wateringDays + " дня"
        );
    }

    /**
     * Постройка дома на своей клетке: клетка становится поселением.
     *
     * @param player сторона
     * @param target клетка под дом
     * @return результат действия
     */
    private ActionResult buildHouse(Player player, MapCell target) {
        if (target == null) {
            return ActionResult.invalid("Не выбрана клетка для постройки дома");
        }

        if (target.owner != player.type) {
            return ActionResult.invalid("Строить дом можно только на своей клетке");
        }

        if (target.house) {
            return ActionResult.invalid("На этой клетке уже есть дом");
        }

        if (player.rice < GameConfig.BUILD_HOUSE_RICE_COST) {
            return ActionResult.invalid("Недостаточно риса для постройки дома");
        }

        if (player.water < GameConfig.BUILD_HOUSE_WATER_COST) {
            return ActionResult.invalid("Недостаточно воды для постройки дома");
        }

        if (player.peasants < GameConfig.BUILD_HOUSE_PEASANT_COST) {
            return ActionResult.invalid("Для постройки дома нужен хотя бы один крестьянин");
        }

        player.spendRice(GameConfig.BUILD_HOUSE_RICE_COST);
        player.spendWater(GameConfig.BUILD_HOUSE_WATER_COST);
        player.spendPeasants(GameConfig.BUILD_HOUSE_PEASANT_COST);

        target.house = true;
        player.houses++;

        return ActionResult.ok(
                "Дом построен на клетке [" + target.row + ":" + target.col + "]"
        );
    }

    /**
     * Укрепление своей клетки: следующий уровень за рис и воду.
     *
     * @param player сторона
     * @param target укрепляемая клетка
     * @return результат действия
     */
    private ActionResult buildFort(Player player, MapCell target) {
        if (target == null) {
            return ActionResult.invalid("Не выбрана клетка для укрепления");
        }

        if (target.owner != player.type) {
            return ActionResult.invalid("Укреплять можно только свои клетки");
        }

        if (target.fortLevel >= GameConfig.FORT_MAX_LEVEL) {
            return ActionResult.invalid(
                    "Укрепление уже максимального уровня (" + GameConfig.FORT_MAX_LEVEL + ")"
            );
        }

        int riceCost = EconomyService.fortRiceCost(target);
        int waterCost = EconomyService.fortWaterCost(target);

        if (player.rice < riceCost) {
            return ActionResult.invalid("Недостаточно риса для укрепления (нужно " + riceCost + ")");
        }

        if (player.water < waterCost) {
            return ActionResult.invalid("Недостаточно воды для укрепления (нужно " + waterCost + ")");
        }

        player.spendRice(riceCost);
        player.spendWater(waterCost);
        target.fortLevel++;

        return ActionResult.ok(
                "Укрепление [" + target.row + ":" + target.col + "] уровня " + target.fortLevel +
                        ": −" + riceCost + " риса, −" + waterCost + " воды. Врагу +" +
                        GameConfig.FORT_DEFENSE_BONUS * target.fortLevel + " крестьян для захвата"
        );
    }

    /**
     * Освоение клетки: трата крестьян и риса, захват и бонусы строения.
     *
     * @param player сторона
     * @param target осваиваемая клетка
     * @return результат действия
     */
    private ActionResult expand(Player player, MapCell target) {
        if (target == null) {
            return ActionResult.invalid("Не выбрана клетка для освоения");
        }

        if (target.owner == player.type) {
            return ActionResult.invalid("Эта территория уже принадлежит вам");
        }

        if (!state.map.isAdjacentToOwned(target, player.type)) {
            return ActionResult.invalid("Осваивать можно только территорию рядом со своей");
        }

        int required = EconomyService.captureRequiredPeasants(target, player.type);
        int riceCost = EconomyService.captureRiceCost(required);

        if (player.rice < riceCost) {
            return ActionResult.invalid("Недостаточно риса для освоения (нужно " + riceCost + ")");
        }

        if (player.peasants >= required) {
            return captureCell(player, target, required, riceCost);
        }

        if (player.peasants > 0) {
            player.peasants--;
        }

        return ActionResult.failedAttempt(
                "Не хватило крестьян для освоения территории. Один крестьянин потерян"
        );
    }

    /**
     * Захват клетки при достаточных ресурсах: списание, смена владельца, бонусы.
     *
     * @param player   сторона
     * @param target   захватываемая клетка
     * @param required потраченные крестьяне
     * @param riceCost потраченный рис
     * @return результат действия
     */
    private ActionResult captureCell(Player player, MapCell target, int required, int riceCost) {
        player.spendPeasants(required);
        player.spendRice(riceCost);
        player.capacityPenalty += GameConfig.EXPANSION_CAPACITY_PENALTY;
        target.owner = player.type;
        target.fortLevel = 0;

        String bonus = applyCaptureBonus(player, target);

        return ActionResult.ok(
                "Территория [" + target.row + ":" + target.col + "] освоена: −" +
                        required + " крестьян, −" + riceCost + " риса (лимит −" +
                        GameConfig.EXPANSION_CAPACITY_PENALTY + " навсегда)" + bonus
        );
    }

    /**
     * Единовременные бонусы строения при захвате клетки.
     *
     * @param player сторона
     * @param target захваченная клетка
     * @return текст бонуса для журнала
     */
    private String applyCaptureBonus(Player player, MapCell target) {
        if (target.modifier == null) {
            return "";
        }

        return switch (target.modifier) {
            case GOLD_VEIN -> {
                player.addRice(GameConfig.GOLD_VEIN_RICE_BONUS);
                yield " (золотая жила: +" + GameConfig.GOLD_VEIN_RICE_BONUS + " риса)";
            }
            case UNDERGROUND_SPRING -> {
                player.addWater(GameConfig.SPRING_WATER_BONUS);
                yield " (источник: +" + GameConfig.SPRING_WATER_BONUS + " воды)";
            }
            case ANCIENT_RUINS -> {
                player.peasants = Math.min(
                        player.peasants + GameConfig.RUINS_PEASANT_BONUS,
                        EconomyService.capacity(player, state.map)
                );
                yield " (руины: +" + GameConfig.RUINS_PEASANT_BONUS + " крестьян)";
            }
            case OLD_WELL -> {
                target.wateredDays = state.difficulty.wateringDays;
                yield " (колодец: клетка полита)";
            }
            default -> " (" + target.modifier.displayName + ")";
        };
    }
}
