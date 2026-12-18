package ru.course.ricegame.config;

/**
 * Единая точка настройки баланса игры: размеры карты, стартовые ресурсы,
 * цены действий, лимиты накопления и эффекты модификаторов клеток.
 */
public final class GameConfig {

    /**
     * Закрытый конструктор: класс содержит только статические константы.
     */
    private GameConfig() {
    }

    // Размер карты
    public static final int MAP_ROWS = 8;
    public static final int MAP_COLS = 8;

    // Стартовые ресурсы
    public static final int START_WATER = 20;
    public static final int START_RICE = 40;
    public static final int START_PEASANTS = 2;
    public static final int START_HOUSES = 1;

    // Вода (базовое значение лёгкого уровня; фактическое задаёт Difficulty)
    public static final int GATHER_WATER_AMOUNT = 6;

    // Полив риса: рис растёт только на ПОЛЯХ (клетках без дома).
    // После полива поле даёт рис несколько дней подряд автоматически
    // (длительность задаёт Difficulty): прирост = плодородность * GROWTH_PER_FERTILITY.
    public static final int WATER_RICE_COST = 1;
    public static final int WATERING_DURATION_DAYS = 3;
    public static final int GROWTH_PER_FERTILITY = 2;

    // Дома и крестьяне
    public static final int HOUSE_PEASANT_PRODUCTION = 1;
    public static final int PEASANTS_PER_HOUSE_CAPACITY = 5;
    public static final int NEW_PEASANT_RICE_COST = 2;

    // Постройка дома: клетка становится поселением и перестаёт быть полем
    public static final int BUILD_HOUSE_RICE_COST = 20;
    public static final int BUILD_HOUSE_WATER_COST = 10;
    public static final int BUILD_HOUSE_PEASANT_COST = 1;

    // Территории
    public static final int MIN_REQUIRED_PEASANTS = 1;
    public static final int MAX_REQUIRED_PEASANTS = 4;
    // Перезахват клетки противника стоит вдвое больше крестьян (рис считается от них)
    public static final int ENEMY_CAPTURE_MULTIPLIER = 2;
    // Каждое освоение навсегда уменьшает лимит крестьян
    public static final int EXPANSION_CAPACITY_PENALTY = 1;
    // Освоение также стоит риса (стоимость = требуемые крестьяне * EXPANSION_RICE_COST)
    public static final int EXPANSION_RICE_COST = 2;

    // Укрепления на своих клетках: цена растёт с уровнем,
    // каждый уровень добавляет врагу требуемых крестьян при перезахвате.
    // При захвате клетки врагом укрепление разрушается.
    public static final int FORT_MAX_LEVEL = 3;
    public static final int FORT_RICE_COST = 12;
    public static final int FORT_WATER_COST = 8;
    public static final int FORT_DEFENSE_BONUS = 2;

    // Победа
    public static final double WIN_CONTROL_RATIO = 0.5;

    // Модификаторы/строения: сколько разных типов появляется на карте за партию
    public static final int MODIFIER_SPAWN_COUNT = 8;

    // Эффекты модификаторов
    public static final int GOLD_VEIN_RICE_BONUS = 15;
    public static final int SPRING_WATER_BONUS = 10;
    public static final int SPRING_DAILY_WATER = 1;
    public static final int RUINS_PEASANT_BONUS = 2;
    public static final int WATCHTOWER_DEFENSE_BONUS = 2;
    public static final int TRADING_POST_DAILY_RICE = 2;
    public static final int GROVE_CAPACITY_BONUS = 3;
    public static final int MAGE_TOWER_EXTRA_MOVE_PERIOD = 3;
    public static final int VALLEY_FERTILITY_MULTIPLIER = 2;

    // Новые строения
    public static final int GRANARY_DAILY_RICE = 3;
    public static final int MILL_DAILY_WATER = 1;
    public static final int MARKET_DAILY_WATER = 1;
    public static final int MARKET_DAILY_RICE = 2;
    public static final int TEMPLE_CAPACITY_BONUS = 4;
    public static final int BARRACKS_DAILY_PEASANT = 1;
    public static final int WAREHOUSE_DAILY_WATER = 3;

    // AI
    public static final int AI_WATER_RESERVE = 8;

    // Лимиты накопления ресурсов (они же максимум полосок в интерфейсе)
    public static final int BAR_MAX_WATER = 100;
    public static final int BAR_MAX_RICE = 200;
}