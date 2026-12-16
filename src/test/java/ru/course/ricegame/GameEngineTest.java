package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.course.ricegame.model.ActionResult;
import ru.course.ricegame.model.ActionType;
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
        assertEquals(waterBefore + 5, engine.getState().player.water);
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
    void expandShouldCaptureAdjacentCellWhenEnoughPeasants() {
        GameEngine engine = new GameEngine();
        engine.setState(MapGenerator.newGame(8, 8, 42L));

        GameState state = engine.getState();
        MapCell target = state.map.getCell(7, 6);
        target.requiredPeasants = 1;
        state.player.peasants = 2;

        ActionResult result = engine.performPlayerAction(ActionType.EXPAND, target);

        assertTrue(result.success);
        assertEquals(Owner.PLAYER, target.owner);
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