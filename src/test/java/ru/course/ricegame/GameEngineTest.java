package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.course.ricegame.ai.SimpleAi;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.ActionResult;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.AiDecision;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.GameEngine;
import ru.course.ricegame.service.MapGenerator;
import ru.course.ricegame.service.SaveLoadService;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameEngineTest {

    @Test
    void newGameShouldCreateRunningStateWithStartCorners() {
        GameEngine engine = new GameEngine();
        engine.newGame();

        GameState state = engine.getState();

        assertEquals(1, state.day);
        assertTrue(state.isRunning());
        assertEquals(Owner.PLAYER, state.map.getCell(7, 7).owner);
        assertEquals(Owner.AI, state.map.getCell(0, 0).owner);
    }

    @Test
    void gatherWaterShouldAddWaterAndAdvanceDay() {
        GameEngine engine = new GameEngine();
        engine.newGame();

        int waterBefore = engine.getState().player.water;

        ActionResult result = engine.performPlayerAction(ActionType.GATHER_WATER, null);

        assertTrue(result.success);
        // +6 набор воды, суточного потребления нет
        assertEquals(waterBefore + 6, engine.getState().player.water);
        assertEquals(2, engine.getState().day);
    }

    @Test
    void expandWithoutTargetShouldNotConsumeTurn() {
        GameEngine engine = new GameEngine();
        engine.newGame();

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, null);

        assertFalse(result.success);
        assertFalse(result.turnConsumed);
        assertEquals(1, engine.getState().day);
    }

    @Test
    void wateringShouldWaterSelectedCellForThreeDays() {
        GameEngine engine = new GameEngine();
        engine.newGame();

        MapCell cell = engine.getState().map.getCell(7, 7);

        ActionResult result = engine.performPlayerAction(ActionType.WATER_RICE, cell);

        assertTrue(result.success);
        assertEquals(2, cell.wateredDays);
    }

    @Test
    void buildHouseShouldPlaceHouseOnSelectedCell() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.owner = Owner.PLAYER;
        state.player.rice = 100;
        state.player.water = 100;
        state.player.peasants = 3;

        ActionResult result = engine.performPlayerAction(ActionType.BUILD_HOUSE, target);

        assertTrue(result.success);
        assertTrue(target.house);
        assertEquals(2, state.player.houses);
    }

    @Test
    void expandShouldCaptureAdjacentCellWhenEnoughPeasants() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        state.player.peasants = 2;
        state.player.houses = 0;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(result.success);
        assertEquals(Owner.PLAYER, target.owner);
        assertEquals(1, state.player.peasants);
        assertEquals(1, state.player.capacityPenalty);
    }

    @Test
    void goldVeinShouldGiveRiceOnCapture() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        target.modifier = CellModifier.GOLD_VEIN;
        state.player.peasants = 2;
        state.player.houses = 0;

        int riceBefore = state.player.rice;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(result.success);
        // +15 золотая жила, −2 риса за освоение (1 крестьянин × 2)
        assertEquals(riceBefore + 13, state.player.rice);
        assertEquals(1, state.player.capacityPenalty);
    }

    @Test
    void buildHouseShouldBeAllowedWithLastPeasant() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.owner = Owner.PLAYER;
        state.player.rice = 100;
        state.player.water = 100;
        state.player.peasants = 1;

        ActionResult result = engine.performPlayerAction(ActionType.BUILD_HOUSE, target);

        assertTrue(result.success);
        assertTrue(target.house);
        assertEquals(2, state.player.houses);
    }

    @Test
    void watchtowerShouldIncreaseDefense() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        target.modifier = CellModifier.WATCHTOWER;
        state.player.peasants = 2;
        state.player.houses = 0;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertFalse(result.success);
        assertTrue(result.turnConsumed);
        assertEquals(Owner.NONE, target.owner);
        assertEquals(1, state.player.peasants);
    }

    @Test
    void mageTowerShouldGrantExtraMoveEveryThirdDay() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        state.map.getCell(7, 7).modifier = CellModifier.MAGE_TOWER;
        state.day = 3;

        engine.performPlayerAction(ActionType.SKIP, null);

        assertEquals(1, state.player.extraMoves);

        int dayBefore = state.day;

        ActionResult extra = engine.performPlayerAction(ActionType.GATHER_WATER, null);

        assertTrue(extra.success);
        assertEquals(dayBefore, state.day);
        assertEquals(0, state.player.extraMoves);
    }

    @Test
    void expandShouldRequireRice() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        state.player.peasants = 2;
        state.player.rice = 1;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertFalse(result.success);
        assertFalse(result.turnConsumed);
        assertEquals(Owner.NONE, target.owner);
    }

    @Test
    void enemyCellShouldCostDoubleToCapture() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.owner = Owner.AI;
        target.requiredPeasants = 2;
        state.player.peasants = 3;
        state.player.houses = 0;
        state.player.rice = 100;
        // без ресурсов AI не построит укрепление на пограничной клетке между попытками;
        // стартовая клетка игрока защищена ценой 1, чтобы AI не захватил её бесплатно
        state.ai.rice = 0;
        state.ai.water = 0;
        state.ai.peasants = 0;
        state.map.getCell(7, 7).requiredPeasants = 1;

        // 2 × 2 = 4 крестьянина нужно, есть только 3 — неудача
        ActionResult failed = engine.performPlayerAction(ActionType.EXPAND, target);

        assertFalse(failed.success);
        assertTrue(failed.turnConsumed);
        assertEquals(Owner.AI, target.owner);
        assertEquals(2, state.player.peasants);

        state.player.peasants = 5;
        state.player.rice = 100;

        ActionResult success = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(success.success, success.message);
        assertEquals(Owner.PLAYER, target.owner);
        assertEquals(1, state.player.peasants);
        // рис тоже удваивается: 4 крестьянина × 2 = 8
        assertEquals(92, state.player.rice);
    }

    @Test
    void buildFortShouldRaiseLevelAndSpendResources() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.owner = Owner.PLAYER;
        state.player.houses = 0;
        state.player.rice = 100;
        state.player.water = 100;

        ActionResult result = engine.performPlayerAction(ActionType.BUILD_FORT, target);

        assertTrue(result.success);
        assertEquals(1, target.fortLevel);
        assertEquals(100 - GameConfig.FORT_RICE_COST, state.player.rice);
        assertEquals(100 - GameConfig.FORT_WATER_COST, state.player.water);
    }

    @Test
    void buildFortShouldRejectEnemyCellAndMaxLevel() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell enemyCell = state.map.getCell(0, 0);
        state.player.rice = 100;
        state.player.water = 100;

        ActionResult onEnemy = engine.performPlayerAction(ActionType.BUILD_FORT, enemyCell);

        assertFalse(onEnemy.success);
        assertFalse(onEnemy.turnConsumed);
        assertEquals(0, enemyCell.fortLevel);

        MapCell ownCell = state.map.getCell(7, 7);
        ownCell.fortLevel = GameConfig.FORT_MAX_LEVEL;

        ActionResult atMax = engine.performPlayerAction(ActionType.BUILD_FORT, ownCell);

        assertFalse(atMax.success);
        assertFalse(atMax.turnConsumed);
        assertEquals(GameConfig.FORT_MAX_LEVEL, ownCell.fortLevel);
    }

    @Test
    void fortShouldIncreaseEnemyCaptureCostAndBreakOnCapture() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.owner = Owner.AI;
        target.requiredPeasants = 1;
        target.fortLevel = 2;
        state.player.houses = 0;
        state.player.peasants = 6;
        state.player.rice = 100;

        // 1 × 2 (враг) + 2 × 2 (укрепление) = 6 крестьян, 12 риса
        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(result.success);
        assertEquals(Owner.PLAYER, target.owner);
        assertEquals(0, state.player.peasants);
        assertEquals(88, state.player.rice);
        assertEquals(0, target.fortLevel);
    }

    @Test
    void normalDifficultyShouldGatherLessWater() {
        GameEngine engine = new GameEngine();
        engine.newGame(Difficulty.NORMAL);

        int waterBefore = engine.getState().player.water;

        ActionResult result = engine.performPlayerAction(ActionType.GATHER_WATER, null);

        assertTrue(result.success);
        assertEquals(waterBefore + Difficulty.NORMAL.gatherWaterAmount, engine.getState().player.water);
        assertTrue(Difficulty.NORMAL.gatherWaterAmount < Difficulty.EASY.gatherWaterAmount);
    }

    @Test
    void hardDifficultyShouldWaterOnlyTwoDays() {
        GameEngine engine = new GameEngine();
        engine.newGame(Difficulty.HARD);

        MapCell cell = engine.getState().map.getCell(7, 7);

        ActionResult result = engine.performPlayerAction(ActionType.WATER_RICE, cell);

        assertTrue(result.success);
        assertEquals(2, Difficulty.HARD.wateringDays);
        // конец дня уже списал один день полива
        assertEquals(1, cell.wateredDays);
    }

    @Test
    void hardDifficultyShouldGiveAiBonusStartResources() {
        GameEngine engine = new GameEngine();
        engine.newGame(Difficulty.HARD);

        GameState state = engine.getState();

        assertEquals(Difficulty.HARD, state.difficulty);
        assertEquals(GameConfig.START_WATER + Difficulty.HARD.aiBonusWater, state.ai.water);
        assertEquals(GameConfig.START_RICE + Difficulty.HARD.aiBonusRice, state.ai.rice);
        assertEquals(GameConfig.START_PEASANTS + Difficulty.HARD.aiBonusPeasants, state.ai.peasants);
        assertEquals(GameConfig.START_WATER, state.player.water);
    }

    @Test
    void hardAiShouldAttackPlayerCellWhenPossible() {
        GameState state = MapGenerator.newGame(8, 8, 42L, Difficulty.HARD);
        state.map.getCell(7, 6).owner = Owner.AI;

        SimpleAi ai = new SimpleAi();
        AiDecision decision = ai.choose(state);

        assertEquals(ActionType.EXPAND, decision.action);
        assertEquals(Owner.PLAYER, decision.target.owner);
    }

    @Test
    void saveAndLoadShouldPreserveDifficulty(@TempDir Path tempDir) throws Exception {
        GameEngine engine = new GameEngine();
        engine.newGame(Difficulty.HARD);

        File file = tempDir.resolve("difficulty.json").toFile();

        SaveLoadService service = new SaveLoadService();
        service.save(engine.getState(), file);

        GameState loaded = service.load(file);

        assertEquals(Difficulty.HARD, loaded.difficulty);
    }

    @Test
    void waterShouldNotExceedStorageCap() {
        GameEngine engine = new GameEngine();
        engine.newGame();
        engine.getState().player.water = GameConfig.BAR_MAX_WATER - 2;

        ActionResult result = engine.performPlayerAction(ActionType.GATHER_WATER, null);

        assertTrue(result.success);
        assertEquals(GameConfig.BAR_MAX_WATER, engine.getState().player.water);
    }

    @Test
    void riceShouldNotExceedStorageCap() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        target.modifier = CellModifier.GOLD_VEIN;
        state.player.peasants = 2;
        state.player.houses = 0;
        state.player.rice = GameConfig.BAR_MAX_RICE - 5;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(result.success);
        assertEquals(GameConfig.BAR_MAX_RICE, state.player.rice);
    }

    @Test
    void ruinsPeasantsShouldNotExceedCapacity() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        target.modifier = CellModifier.ANCIENT_RUINS;
        state.player.peasants = 1;
        state.player.houses = 0;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(result.success);
        assertEquals(1, state.player.peasants);
    }

    @Test
    void loadShouldClampResourcesToCaps(@TempDir Path tempDir) throws Exception {
        GameEngine engine = new GameEngine();
        engine.newGame();
        engine.getState().player.water = 500;
        engine.getState().player.rice = 5000;

        File file = tempDir.resolve("caps.json").toFile();

        SaveLoadService service = new SaveLoadService();
        service.save(engine.getState(), file);

        GameState loaded = service.load(file);

        assertEquals(GameConfig.BAR_MAX_WATER, loaded.player.water);
        assertEquals(GameConfig.BAR_MAX_RICE, loaded.player.rice);
    }

    @Test
    void aiShouldExpandInsteadOfWateringWhenAffordable() {
        GameState state = MapGenerator.newGame(8, 8, 42L, Difficulty.EASY);

        MapCell field = state.map.getCell(0, 1);
        field.owner = Owner.AI;
        field.wateredDays = 0;

        MapCell target = state.map.getCell(0, 2);
        target.requiredPeasants = 1;

        state.ai.peasants = 2;
        state.ai.rice = 50;
        state.ai.water = 20;

        AiDecision decision = new SimpleAi().choose(state);

        assertEquals(ActionType.EXPAND, decision.action);
        assertEquals(target, decision.target);
    }

    @Test
    void aiShouldNotWaterFieldsAtRiceCap() {
        GameState state = MapGenerator.newGame(8, 8, 42L, Difficulty.EASY);

        MapCell field = state.map.getCell(0, 1);
        field.owner = Owner.AI;
        field.wateredDays = 0;

        state.ai.peasants = 0;
        state.ai.rice = GameConfig.BAR_MAX_RICE;
        state.ai.water = 20;

        AiDecision decision = new SimpleAi().choose(state);

        assertEquals(ActionType.GATHER_WATER, decision.action);
    }

    @Test
    void aiShouldSkipWhenNothingUsefulLeft() {
        GameState state = MapGenerator.newGame(8, 8, 42L, Difficulty.EASY);

        state.ai.peasants = 0;
        state.ai.rice = GameConfig.BAR_MAX_RICE;
        state.ai.water = GameConfig.BAR_MAX_WATER;

        AiDecision decision = new SimpleAi().choose(state);

        assertEquals(ActionType.SKIP, decision.action);
    }

    @Test
    void saveAndLoadShouldRestoreState(@TempDir Path tempDir) throws Exception {
        GameEngine engine = new GameEngine();
        engine.newGame();
        engine.performPlayerAction(ActionType.GATHER_WATER, null);

        File file = tempDir.resolve("save.json").toFile();

        SaveLoadService service = new SaveLoadService();
        service.save(engine.getState(), file);

        GameState loaded = service.load(file);

        assertEquals(engine.getState().day, loaded.day);
        assertEquals(engine.getState().player.water, loaded.player.water);
        assertEquals(engine.getState().player.rice, loaded.player.rice);
        assertEquals(
                engine.getState().map.countTerritories(Owner.PLAYER),
                loaded.map.countTerritories(Owner.PLAYER)
        );
        assertFalse(loaded.player.history.isEmpty());
    }
}