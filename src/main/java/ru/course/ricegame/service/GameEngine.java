package ru.course.ricegame.service;

import ru.course.ricegame.ai.SimpleAi;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.ActionResult;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.AiDecision;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;

public class GameEngine {

    private GameState state;

    private final SimpleAi ai = new SimpleAi();

    public GameState getState() {
        return state;
    }

    public void setState(GameState state) {
        this.state = state;
    }

    public void newGame() {
        this.state = MapGenerator.newGame(
                GameConfig.MAP_ROWS,
                GameConfig.MAP_COLS,
                System.nanoTime()
        );
    }

    public ActionResult performPlayerAction(ActionType action, MapCell target) {
        if (state == null || !state.isRunning()) {
            return ActionResult.invalid("Игра уже завершена");
        }

        ActionResult result = applyAction(state.player, action, target);

        if (!result.success && !result.turnConsumed) {
            return result;
        }

        doAiTurn();
        endDay();

        return result;
    }

    private void doAiTurn() {
        if (!state.isRunning()) {
            return;
        }

        AiDecision decision = ai.choose(state);

        ActionResult result = applyAction(
                state.ai,
                decision.action,
                decision.target
        );

        if (!result.success && !result.turnConsumed) {
            applyAction(state.ai, ActionType.SKIP, null);
        }
    }

    private void endDay() {
        EconomyService.endDay(state.player);
        EconomyService.endDay(state.ai);

        state.status = VictoryService.check(state.map);

        StatisticsService.record(state);

        if (state.isRunning()) {
            state.day++;
        }
    }

    private ActionResult applyAction(Player player, ActionType action, MapCell target) {
        return switch (action) {
            case GATHER_WATER -> gatherWater(player);
            case WATER_RICE -> waterRice(player);
            case BUILD_HOUSE -> buildHouse(player);
            case EXPAND -> expand(player, target);
            case SKIP -> ActionResult.ok("Ход пропущен");
        };
    }

    private ActionResult gatherWater(Player player) {
        player.addWater(GameConfig.GATHER_WATER_AMOUNT);

        return ActionResult.ok(
                "Набрано " + GameConfig.GATHER_WATER_AMOUNT + " воды"
        );
    }

    private ActionResult waterRice(Player player) {
        if (player.riceWatered) {
            return ActionResult.invalid("Рис уже полит в этот день");
        }

        if (!player.spendWater(GameConfig.WATER_RICE_COST)) {
            return ActionResult.invalid("Недостаточно воды для полива");
        }

        player.riceWatered = true;

        return ActionResult.ok("Рис полит. Следующий рост будет больше");
    }

    private ActionResult buildHouse(Player player) {
        if (player.rice < GameConfig.BUILD_HOUSE_RICE_COST) {
            return ActionResult.invalid("Недостаточно риса для постройки дома");
        }

        if (player.water < GameConfig.BUILD_HOUSE_WATER_COST) {
            return ActionResult.invalid("Недостаточно воды для постройки дома");
        }

        if (player.peasants <= GameConfig.BUILD_HOUSE_PEASANT_COST) {
            return ActionResult.invalid(
                    "Для постройки дома нужен крестьянин, но нельзя остаться без крестьян"
            );
        }

        player.spendRice(GameConfig.BUILD_HOUSE_RICE_COST);
        player.spendWater(GameConfig.BUILD_HOUSE_WATER_COST);
        player.spendPeasants(GameConfig.BUILD_HOUSE_PEASANT_COST);

        player.houses++;

        return ActionResult.ok("Построен новый дом крестьянина");
    }

    private ActionResult expand(Player player, MapCell target) {
        if (target == null) {
            return ActionResult.invalid("Не выбрана клетка для освоения");
        }

        if (target.owner == player.type) {
            return ActionResult.invalid("Эта территория уже принадлежит вам");
        }

        if (!state.map.isAdjacentToOwned(target, player.type)) {
            return ActionResult.invalid(
                    "Осваивать можно только территорию рядом со своей"
            );
        }

        int required = target.requiredPeasants;

        Owner enemy = player.type == Owner.PLAYER ? Owner.AI : Owner.PLAYER;

        if (target.owner == enemy) {
            required += GameConfig.ENEMY_DEFENSE_BONUS;
        }

        if (player.peasants >= required) {
            target.owner = player.type;

            return ActionResult.ok(
                    "Территория [" + target.row + ":" + target.col + "] освоена"
            );
        }

        if (player.peasants > 0) {
            player.peasants--;
        }

        return ActionResult.failedAttempt(
                "Не хватило крестьян для освоения территории. Один крестьянин потерян"
        );
    }
}