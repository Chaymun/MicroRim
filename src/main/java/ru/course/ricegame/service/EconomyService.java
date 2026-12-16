package ru.course.ricegame.service;

import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.Player;

public class EconomyService {

    public static void endDay(Player player) {
        createPeasants(player);

        int growth = GameConfig.BASE_RICE_GROWTH;

        if (player.riceWatered) {
            growth += GameConfig.WATERED_RICE_BONUS;
        }

        player.ricePool = Math.min(
                GameConfig.MAX_RICE_POOL,
                player.ricePool + growth
        );

        int harvestCapacity = player.peasants * GameConfig.HARVEST_PER_PEASANT;
        int harvest = Math.min(player.ricePool, harvestCapacity);

        player.ricePool -= harvest;
        player.addRice(harvest);

        player.riceWatered = false;
    }

    private static void createPeasants(Player player) {
        int capacity = player.houses * GameConfig.PEASANTS_PER_HOUSE_CAPACITY;
        int maxCreation = player.houses * GameConfig.HOUSE_PEASANT_PRODUCTION;
        int created = 0;

        while (
                created < maxCreation &&
                player.peasants < capacity &&
                player.rice >= GameConfig.NEW_PEASANT_RICE_COST
        ) {
            player.peasants++;
            player.rice -= GameConfig.NEW_PEASANT_RICE_COST;
            created++;
        }
    }
}