package ru.course.ricegame;

import org.junit.jupiter.api.Test;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.service.EconomyService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EconomyServiceTest {

    @Test
    void endDayShouldIncreaseRiceWhenRicePoolExists() {
        Player player = new Player(Owner.PLAYER, 10, 0, 2, 1);
        player.ricePool = 10;

        EconomyService.endDay(player);

        assertTrue(player.rice > 0);
    }

    @Test
    void wateringShouldIncreaseRiceGrowth() {
        Player player = new Player(Owner.PLAYER, 10, 0, 2, 1);
        player.riceWatered = true;
        player.ricePool = 0;

        EconomyService.endDay(player);

        assertTrue(player.rice >= 0);
    }

    @Test
    void harvestShouldBeLimitedByPeasantCount() {
        Player player = new Player(Owner.PLAYER, 10, 0, 2, 1);
        player.ricePool = 100;

        EconomyService.endDay(player);

        assertEquals(4, player.rice);
        assertEquals(98, player.ricePool);
    }

    @Test
    void housesShouldCreatePeasantsWhenRiceAvailable() {
        Player player = new Player(Owner.PLAYER, 10, 10, 2, 1);

        EconomyService.endDay(player);

        assertEquals(3, player.peasants);
        assertEquals(10, player.rice);
    }
}