package ru.course.ricegame.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Сохранение и загрузка партии в JSON-файл.
 */
public class SaveLoadService {

    private static final Logger LOG = LogManager.getLogger(SaveLoadService.class);

    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Настраивает mapper: неизвестные поля старых сохранений игнорируются.
     */
    public SaveLoadService() {
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * Записывает состояние партии в JSON-файл.
     *
     * @param state состояние партии
     * @param file  целевой файл
     * @throws IOException при ошибке записи
     */
    public void save(GameState state, File file) throws IOException {
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, state);
        LOG.info("Игра сохранена в {}", file.getAbsolutePath());
    }

    /**
     * Читает состояние партии из JSON-файла и проверяет его целостность.
     *
     * @param file файл сохранения
     * @return восстановленное состояние
     * @throws IOException при ошибке чтения или повреждённом файле
     */
    public GameState load(File file) throws IOException {
        GameState state = mapper.readValue(file, GameState.class);

        validate(state, file);
        restoreHistory(state);
        clampResources(state);

        LOG.info("Игра загружена из {}", file.getAbsolutePath());
        return state;
    }

    /**
     * Проверяет, что в сохранении есть карта и обе стороны.
     *
     * @param state загруженное состояние
     * @param file  файл сохранения (для текста ошибки)
     * @throws IOException если сохранение повреждено
     */
    private void validate(GameState state, File file) throws IOException {
        if (state == null || state.map == null || state.player == null || state.ai == null) {
            LOG.error("Повреждённое сохранение: {}", file.getAbsolutePath());
            throw new IOException("Файл сохранения повреждён: " + file.getName());
        }
    }

    /**
     * Приводит запасы загруженной партии к лимитам накопления.
     *
     * @param state загруженное состояние
     */
    private void clampResources(GameState state) {
        clampPlayer(state.player, state);
        clampPlayer(state.ai, state);
    }

    /**
     * Обрезает воду, рис и крестьян стороны по лимитам.
     *
     * @param player сторона
     * @param state  состояние партии (карта для вместимости)
     */
    private void clampPlayer(Player player, GameState state) {
        player.water = Math.min(player.water, GameConfig.BAR_MAX_WATER);
        player.rice = Math.min(player.rice, GameConfig.BAR_MAX_RICE);
        player.peasants = Math.min(player.peasants, EconomyService.capacity(player, state.map));
    }

    /**
     * Восстанавливает отсутствующие списки истории у старых сохранений.
     *
     * @param state загруженное состояние
     */
    private void restoreHistory(GameState state) {
        if (state.player.history == null) {
            state.player.history = new ArrayList<>();
        }

        if (state.ai.history == null) {
            state.ai.history = new ArrayList<>();
        }
    }
}
