package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.service.EconomyService;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EconomyServiceTest {

    private GameMap mapWithPlayerCell(
            int fertility,
            boolean house,
            int wateredDays,
            CellModifier modifier
    ) {
        GameMap map = new GameMap(8, 8);

        MapCell cell = map.getCell(7, 7);
        cell.owner = Owner.PLAYER;
        cell.fertility = fertility;
        cell.house = house;
        cell.wateredDays = wateredDays;
        cell.modifier = modifier;

        return map;
    }

    @Test
    void wateredFieldShouldAutoGrowRice() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(3, false, 3, null);

        EconomyService.endDay(player, map);

        // автосбор: 3 * 2 = 6 риса, без участия крестьян
        assertEquals(16, player.rice);
        assertEquals(2, map.getCell(7, 7).wateredDays);
    }

    @Test
    void houseCellShouldNotGrowRice() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(3, true, 3, null);

        EconomyService.endDay(player, map);

        assertEquals(10, player.rice);
        assertEquals(2, map.getCell(7, 7).wateredDays);
    }

    @Test
    void dryFieldShouldNotGrowRice() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(3, false, 0, null);

        EconomyService.endDay(player, map);

        assertEquals(10, player.rice);
    }

    @Test
    void capacityShouldSubtractPermanentPenalty() {
        Player player = new Player(Owner.PLAYER, 10, 10, 2, 2);
        player.capacityPenalty = 3;
        GameMap map = new GameMap(8, 8);

        assertEquals(7, EconomyService.capacity(player, map));
    }

    @Test
    void templeShouldIncreaseCapacity() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 1);
        GameMap map = mapWithPlayerCell(1, false, 0, CellModifier.TEMPLE);

        assertEquals(9, EconomyService.capacity(player, map));
    }

    @Test
    void oldWellShouldKeepFieldWatered() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(2, false, 1, CellModifier.OLD_WELL);

        EconomyService.endDay(player, map);
        EconomyService.endDay(player, map);

        assertEquals(1, map.getCell(7, 7).wateredDays);
        assertEquals(18, player.rice);
    }

    @Test
    void fertileValleyShouldDoubleGrowth() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(2, false, 1, CellModifier.FERTILE_VALLEY);

        EconomyService.endDay(player, map);

        assertEquals(18, player.rice);
    }

    @Test
    void tradingPostShouldGiveDailyRice() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(1, false, 0, CellModifier.TRADING_POST);

        EconomyService.endDay(player, map);

        assertEquals(12, player.rice);
    }

    @Test
    void granaryShouldGiveDailyRice() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(1, false, 0, CellModifier.GRANARY);

        EconomyService.endDay(player, map);

        assertEquals(13, player.rice);
    }

    @Test
    void marketShouldGiveWaterAndRice() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 0);
        GameMap map = mapWithPlayerCell(1, false, 0, CellModifier.MARKET);

        EconomyService.endDay(player, map);

        assertEquals(11, player.water);
        assertEquals(12, player.rice);
    }

    @Test
    void barracksShouldGiveFreePeasant() {
        Player player = new Player(Owner.PLAYER, 10, 0, 0, 0);
        GameMap map = mapWithPlayerCell(1, false, 0, CellModifier.BARRACKS);

        EconomyService.endDay(player, map);

        assertEquals(1, player.peasants);
        assertEquals(0, player.rice);
    }

    @Test
    void housesShouldCreateOnePeasantPerDay() {
        Player player = new Player(Owner.PLAYER, 10, 10, 0, 1);
        GameMap map = mapWithPlayerCell(1, false, 0, null);

        EconomyService.endDay(player, map);

        assertEquals(1, player.peasants);
        assertEquals(8, player.rice);
    }
}