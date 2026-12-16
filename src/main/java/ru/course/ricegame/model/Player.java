package ru.course.ricegame.model;

import java.util.ArrayList;
import java.util.List;

public class Player {

    public Owner type;

    public int water;
    public int rice;
    public int ricePool;

    public int peasants;
    public int houses;

    public boolean riceWatered;

    public List<PlayerSnapshot> history = new ArrayList<>();

    public Player() {
    }

    public Player(Owner type, int water, int rice, int peasants, int houses) {
        this.type = type;
        this.water = water;
        this.rice = rice;
        this.peasants = peasants;
        this.houses = houses;
        this.ricePool = 0;
        this.riceWatered = false;
    }

    public boolean spendWater(int amount) {
        if (water < amount) {
            return false;
        }

        water -= amount;
        return true;
    }

    public boolean spendRice(int amount) {
        if (rice < amount) {
            return false;
        }

        rice -= amount;
        return true;
    }

    public boolean spendPeasants(int amount) {
        if (peasants < amount) {
            return false;
        }

        peasants -= amount;
        return true;
    }

    public void addWater(int amount) {
        water += amount;
    }

    public void addRice(int amount) {
        rice += amount;
    }

    public void addSnapshot(PlayerSnapshot snapshot) {
        history.add(snapshot);
    }
}