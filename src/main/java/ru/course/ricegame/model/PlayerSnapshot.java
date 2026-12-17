package ru.course.ricegame.model;

/**
 * Снимок показателей стороны на конец дня — история для статистики и сохранения.
 */
public class PlayerSnapshot {

    public int day;
    public int water;
    public int rice;
    public int ricePool;
    public int peasants;
    public int houses;
    public int territories;

    /**
     * Пустой снимок для десериализации JSON.
     */
    public PlayerSnapshot() {
    }

    /**
     * Создаёт снимок показателей стороны.
     *
     * @param day         номер дня
     * @param water       запас воды
     * @param rice        запас риса
     * @param ricePool    служебный пул риса (не используется экономикой)
     * @param peasants    число крестьян
     * @param houses      число домов
     * @param territories число территорий
     */
    public PlayerSnapshot(
            int day,
            int water,
            int rice,
            int ricePool,
            int peasants,
            int houses,
            int territories
    ) {
        this.day = day;
        this.water = water;
        this.rice = rice;
        this.ricePool = ricePool;
        this.peasants = peasants;
        this.houses = houses;
        this.territories = territories;
    }
}
