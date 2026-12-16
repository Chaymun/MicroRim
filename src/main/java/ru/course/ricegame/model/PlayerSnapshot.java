package ru.course.ricegame.model;

public class PlayerSnapshot {

    public int day;
    public int water;
    public int rice;
    public int ricePool;
    public int peasants;
    public int houses;
    public int territories;

    public PlayerSnapshot() {
    }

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