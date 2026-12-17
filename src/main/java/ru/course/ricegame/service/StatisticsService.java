package ru.course.ricegame.service;

import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.model.PlayerSnapshot;

/**
 * Статистика: снимки показателей обеих сторон на каждый день партии.
 */
public class StatisticsService {

    /**
     * Записывает снимки текущего дня партии.
     *
     * @param state состояние партии
     */
    public static void record(GameState state) {
        record(state, state.day);
    }

    /**
     * Записывает снимки обеих сторон за указанный день.
     *
     * @param state состояние партии
     * @param day   номер дня снимка
     */
    public static void record(GameState state, int day) {
        state.player.addSnapshot(createSnapshot(state, day, state.player));
        state.ai.addSnapshot(createSnapshot(state, day, state.ai));
    }

    /**
     * Собирает снимок показателей стороны.
     *
     * @param state состояние партии
     * @param day   номер дня
     * @param owner сторона снимка
     * @return снимок показателей
     */
    private static PlayerSnapshot createSnapshot(GameState state, int day, Player owner) {
        return new PlayerSnapshot(
                day,
                owner.water,
                owner.rice,
                owner.ricePool,
                owner.peasants,
                owner.houses,
                state.map.countTerritories(owner.type)
        );
    }
}
