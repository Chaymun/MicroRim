package ru.course.ricegame.service;

import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.PlayerSnapshot;

public class StatisticsService {

    public static void record(GameState state) {
        record(state, state.day);
    }

    public static void record(GameState state, int day) {
        state.player.addSnapshot(createSnapshot(state, day, Owner.PLAYER));
        state.ai.addSnapshot(createSnapshot(state, day, Owner.AI));
    }

    private static PlayerSnapshot createSnapshot(GameState state, int day, Owner owner) {
        if (owner == Owner.PLAYER) {
            return new PlayerSnapshot(
                    day,
                    state.player.water,
                    state.player.rice,
                    state.player.ricePool,
                    state.player.peasants,
                    state.player.houses,
                    state.map.countTerritories(owner)
            );
        }

        return new PlayerSnapshot(
                day,
                state.ai.water,
                state.ai.rice,
                state.ai.ricePool,
                state.ai.peasants,
                state.ai.houses,
                state.map.countTerritories(owner)
        );
    }
}