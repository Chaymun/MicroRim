package ru.course.ricegame.config;

public final class GameConfig {

    private GameConfig() {
    }

    // Размер карты
    public static final int MAP_ROWS = 8;
    public static final int MAP_COLS = 8;

    // Стартовые ресурсы
    public static final int START_WATER = 12;
    public static final int START_RICE = 30;
    public static final int START_PEASANTS = 2;
    public static final int START_HOUSES = 1;

    // Вода
    public static final int GATHER_WATER_AMOUNT = 5;

    // Полив риса
    public static final int WATER_RICE_COST = 1;
    public static final int BASE_RICE_GROWTH = 2;
    public static final int WATERED_RICE_BONUS = 4;
    public static final int MAX_RICE_POOL = 999;

    // Сбор риса
    public static final int HARVEST_PER_PEASANT = 2;

    // Дома и крестьяне
    public static final int HOUSE_PEASANT_PRODUCTION = 1;
    public static final int PEASANTS_PER_HOUSE_CAPACITY = 3;
    public static final int NEW_PEASANT_RICE_COST = 2;

    // Постройка дома
    public static final int BUILD_HOUSE_RICE_COST = 20;
    public static final int BUILD_HOUSE_WATER_COST = 10;
    public static final int BUILD_HOUSE_PEASANT_COST = 1;

    // Территории
    public static final int MIN_REQUIRED_PEASANTS = 1;
    public static final int MAX_REQUIRED_PEASANTS = 4;
    public static final int ENEMY_DEFENSE_BONUS = 2;

    // Победа
    public static final double WIN_CONTROL_RATIO = 0.5;

    // AI
    public static final int AI_WATER_RESERVE = 6;
}