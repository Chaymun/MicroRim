package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.VictoryService;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VictoryServiceTest {

    @Test
    void requiredTerritoryShouldBeHalfOfFieldRoundedUp() {
        assertEquals(32, VictoryService.requiredTerritory(new GameMap(8, 8)));
        assertEquals(13, VictoryService.requiredTerritory(new GameMap(5, 5)));
    }

    @Test
    void checkShouldReturnRunningAtStart() {
        GameMap map = new GameMap(8, 8);
        map.getCell(0, 0).owner = Owner.AI;
        map.getCell(7, 7).owner = Owner.PLAYER;

        assertEquals(GameStatus.RUNNING, VictoryService.check(map));
    }

    @Test
    void checkShouldDetectPlayerWin() {
        GameMap map = new GameMap(8, 8);

        int owned = 0;
        for (MapCell cell : map.getAllCells()) {
            if (owned < 32) {
                cell.owner = Owner.PLAYER;
                owned++;
            }
        }

        assertEquals(GameStatus.PLAYER_WIN, VictoryService.check(map));
    }

    @Test
    void checkShouldDetectAiWin() {
        GameMap map = new GameMap(8, 8);

        int owned = 0;
        for (MapCell cell : map.getAllCells()) {
            if (owned < 32) {
                cell.owner = Owner.AI;
                owned++;
            }
        }

        assertEquals(GameStatus.AI_WIN, VictoryService.check(map));
    }

    @Test
    void checkShouldDetectDrawWhenBothReachThreshold() {
        GameMap map = new GameMap(8, 8);

        int index = 0;
        for (MapCell cell : map.getAllCells()) {
            cell.owner = index < 32 ? Owner.PLAYER : Owner.AI;
            index++;
        }

        assertEquals(GameStatus.DRAW, VictoryService.check(map));
    }

    @Test
    void checkShouldDetectWinWhenAllEnemyCellsCaptured() {
        GameMap map = new GameMap(8, 8);
        map.getCell(7, 7).owner = Owner.PLAYER;

        assertEquals(GameStatus.PLAYER_WIN, VictoryService.check(map));
    }

    @Test
    void checkShouldDetectAiWinWhenAllPlayerCellsCaptured() {
        GameMap map = new GameMap(8, 8);
        map.getCell(0, 0).owner = Owner.AI;

        assertEquals(GameStatus.AI_WIN, VictoryService.check(map));
    }

    @Test
    void checkShouldStayRunningWhenNobodyOwnsCells() {
        assertEquals(GameStatus.RUNNING, VictoryService.check(new GameMap(8, 8)));
    }
}