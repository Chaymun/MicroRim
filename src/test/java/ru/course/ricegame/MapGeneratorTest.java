package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.MapGenerator;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapGeneratorTest {

    @Test
    void sameSeedShouldProduceIdenticalMaps() {
        GameState first = MapGenerator.newGame(8, 8, 42L);
        GameState second = MapGenerator.newGame(8, 8, 42L);

        for (MapCell cell : first.map.getAllCells()) {
            MapCell twin = second.map.getCell(cell.row, cell.col);

            assertEquals(cell.owner, twin.owner);
            assertEquals(cell.requiredPeasants, twin.requiredPeasants);
            assertEquals(cell.fertility, twin.fertility);
            assertEquals(cell.modifier, twin.modifier);
        }
    }

    @Test
    void startCellsShouldBeHousesInOppositeCorners() {
        GameState state = MapGenerator.newGame(8, 8, 42L);

        MapCell aiStart = state.map.getCell(0, 0);
        MapCell playerStart = state.map.getCell(7, 7);

        assertEquals(Owner.AI, aiStart.owner);
        assertEquals(Owner.PLAYER, playerStart.owner);
        assertTrue(aiStart.house);
        assertTrue(playerStart.house);
        assertEquals(GameConfig.MIN_REQUIRED_PEASANTS, aiStart.requiredPeasants);
        assertEquals(GameConfig.MIN_REQUIRED_PEASANTS, playerStart.requiredPeasants);
    }

    @Test
    void cellPricesShouldStayWithinConfiguredRange() {
        GameState state = MapGenerator.newGame(8, 8, 42L);

        for (MapCell cell : state.map.getAllCells()) {
            assertTrue(cell.requiredPeasants >= GameConfig.MIN_REQUIRED_PEASANTS);
            assertTrue(cell.requiredPeasants <= GameConfig.MAX_REQUIRED_PEASANTS);
        }
    }

    @Test
    void shouldPlaceSpawnCountDistinctModifiersOffStarts() {
        GameState state = MapGenerator.newGame(8, 8, 42L);

        Set<CellModifier> placed = new HashSet<>();

        for (MapCell cell : state.map.getAllCells()) {
            if (cell.modifier != null) {
                placed.add(cell.modifier);
            }
        }

        assertEquals(GameConfig.MODIFIER_SPAWN_COUNT, placed.size());
        assertNull(state.map.getCell(0, 0).modifier);
        assertNull(state.map.getCell(7, 7).modifier);
    }

    @Test
    void newGameShouldBeRunningWithInitialStatistics() {
        GameState state = MapGenerator.newGame(8, 8, 42L);

        assertEquals(1, state.day);
        assertEquals(GameStatus.RUNNING, state.status);
        assertFalse(state.player.history.isEmpty());
        assertFalse(state.ai.history.isEmpty());
    }
}
