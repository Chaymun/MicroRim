package ru.course.ricegame.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import ru.course.ricegame.model.GameState;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class SaveLoadService {

    private final ObjectMapper mapper = new ObjectMapper();

    public SaveLoadService() {
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public void save(GameState state, File file) throws IOException {
        mapper.writerWithDefaultPrettyPrinter()
                .writeValue(file, state);
    }

    public GameState load(File file) throws IOException {
        GameState state = mapper.readValue(file, GameState.class);

        if (state != null) {
            if (state.player != null && state.player.history == null) {
                state.player.history = new ArrayList<>();
            }

            if (state.ai != null && state.ai.history == null) {
                state.ai.history = new ArrayList<>();
            }
        }

        return state;
    }
}