package ru.course.ricegame.model;

import ru.course.ricegame.config.GameConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Сторона конфликта (игрок или компьютер): ресурсы, население, дома и история снимков.
 */
public class Player {

    public Owner type;

    public int water;
    public int rice;
    public int ricePool;

    public int peasants;
    public int houses;

    public int capacityPenalty;

    public int extraMoves;

    public List<PlayerSnapshot> history = new ArrayList<>();

    /**
     * Пустая сторона для десериализации JSON.
     */
    public Player() {
    }

    /**
     * Создаёт сторону со стартовыми запасами.
     *
     * @param type     игрок или компьютер
     * @param water    стартовая вода
     * @param rice     стартовый рис
     * @param peasants стартовые крестьяне
     * @param houses   стартовые дома
     */
    public Player(Owner type, int water, int rice, int peasants, int houses) {
        this.type = type;
        this.water = water;
        this.rice = rice;
        this.peasants = peasants;
        this.houses = houses;
        this.ricePool = 0;
    }

    /**
     * Списывает воду, если её хватает.
     *
     * @param amount требуемое количество
     * @return true при успешном списании
     */
    public boolean spendWater(int amount) {
        if (water < amount) {
            return false;
        }

        water -= amount;
        return true;
    }

    /**
     * Списывает рис, если его хватает.
     *
     * @param amount требуемое количество
     * @return true при успешном списании
     */
    public boolean spendRice(int amount) {
        if (rice < amount) {
            return false;
        }

        rice -= amount;
        return true;
    }

    /**
     * Списывает крестьян, если их хватает.
     *
     * @param amount требуемое количество
     * @return true при успешном списании
     */
    public boolean spendPeasants(int amount) {
        if (peasants < amount) {
            return false;
        }

        peasants -= amount;
        return true;
    }

    /**
     * Добавляет воду к запасу, не превышая лимит накопления.
     *
     * @param amount прибавка воды
     */
    public void addWater(int amount) {
        water = Math.min(water + amount, GameConfig.BAR_MAX_WATER);
    }

    /**
     * Добавляет рис к запасу, не превышая лимит накопления.
     *
     * @param amount прибавка риса
     */
    public void addRice(int amount) {
        rice = Math.min(rice + amount, GameConfig.BAR_MAX_RICE);
    }

    /**
     * Добавляет снимок показателей в историю стороны.
     *
     * @param snapshot снимок конца дня
     */
    public void addSnapshot(PlayerSnapshot snapshot) {
        history.add(snapshot);
    }
}
