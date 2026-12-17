package ru.course.ricegame.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Генератор новой партии: случайная карта, стартовые клетки и расстановка строений.
 */
public class MapGenerator {

    private static final Logger LOG = LogManager.getLogger(MapGenerator.class);

    /**
     * Новая партия на лёгком уровне сложности.
     *
     * @param rows строки карты
     * @param cols столбцы карты
     * @param seed зерно генератора случайных чисел
     * @return начальное состояние партии
     */
    public static GameState newGame(int rows, int cols, long seed) {
        return newGame(rows, cols, seed, Difficulty.EASY);
    }

    /**
     * Новая партия на выбранном уровне сложности.
     *
     * @param rows       строки карты
     * @param cols       столбцы карты
     * @param seed       зерно генератора случайных чисел
     * @param difficulty уровень сложности
     * @return начальное состояние партии
     */
    public static GameState newGame(int rows, int cols, long seed, Difficulty difficulty) {
        Random random = new Random(seed);

        GameMap map = new GameMap(rows, cols);
        fillCells(map, random);
        placeStarts(map, rows, cols);
        placeModifiers(map, random, rows, cols);

        GameState state = new GameState();
        state.map = map;
        state.player = new Player(
                Owner.PLAYER,
                GameConfig.START_WATER,
                GameConfig.START_RICE,
                GameConfig.START_PEASANTS,
                GameConfig.START_HOUSES
        );
        state.ai = new Player(
                Owner.AI,
                GameConfig.START_WATER + difficulty.aiBonusWater,
                GameConfig.START_RICE + difficulty.aiBonusRice,
                GameConfig.START_PEASANTS + difficulty.aiBonusPeasants,
                GameConfig.START_HOUSES
        );
        state.day = 1;
        state.difficulty = difficulty;
        state.status = GameStatus.RUNNING;

        StatisticsService.record(state, 0);

        LOG.info("Карта {}x{} сгенерирована (seed={}), строений: {}",
                rows, cols, seed, GameConfig.MODIFIER_SPAWN_COUNT);

        return state;
    }

    /**
     * Задаёт случайную цену освоения и плодородность каждой клетки.
     *
     * @param map    игровое поле
     * @param random генератор случайных чисел
     */
    private static void fillCells(GameMap map, Random random) {
        for (MapCell cell : map.getAllCells()) {
            int required = GameConfig.MIN_REQUIRED_PEASANTS +
                    random.nextInt(
                            GameConfig.MAX_REQUIRED_PEASANTS -
                            GameConfig.MIN_REQUIRED_PEASANTS + 1
                    );

            cell.requiredPeasants = required;
            cell.fertility = required;
            cell.owner = Owner.NONE;
        }
    }

    /**
     * Стартовые поселения: игрок внизу справа, компьютер вверху слева.
     * Базовая цена освоения не нулевая, чтобы дом нельзя было захватить бесплатно.
     *
     * @param map  игровое поле
     * @param rows строки карты
     * @param cols столбцы карты
     */
    private static void placeStarts(GameMap map, int rows, int cols) {
        MapCell aiStart = map.getCell(0, 0);
        aiStart.owner = Owner.AI;
        aiStart.requiredPeasants = GameConfig.MIN_REQUIRED_PEASANTS;
        aiStart.fertility = 1;
        aiStart.house = true;

        MapCell playerStart = map.getCell(rows - 1, cols - 1);
        playerStart.owner = Owner.PLAYER;
        playerStart.requiredPeasants = GameConfig.MIN_REQUIRED_PEASANTS;
        playerStart.fertility = 1;
        playerStart.house = true;
    }

    /**
     * Расставляет случайные типы строений, чаще у краёв карты.
     *
     * @param map    игровое поле
     * @param random генератор случайных чисел
     * @param rows   строки карты
     * @param cols   столбцы карты
     */
    private static void placeModifiers(GameMap map, Random random, int rows, int cols) {
        Map<Boolean, List<MapCell>> pools = map.getAllCells().stream()
                .filter(cell -> cell.owner == Owner.NONE)
                .collect(Collectors.partitioningBy(cell -> isEdge(cell, rows, cols)));

        List<MapCell> edgeCells = new ArrayList<>(pools.get(true));
        List<MapCell> innerCells = new ArrayList<>(pools.get(false));

        List<CellModifier> modifiers = new ArrayList<>(Arrays.asList(CellModifier.values()));
        Collections.shuffle(modifiers, random);

        int spawnCount = Math.min(GameConfig.MODIFIER_SPAWN_COUNT, modifiers.size());
        modifiers = modifiers.subList(0, spawnCount);

        for (CellModifier modifier : modifiers) {
            MapCell cell = pickModifierCell(random, edgeCells, innerCells);

            if (cell == null) {
                return;
            }

            cell.modifier = modifier;
        }
    }

    /**
     * Клетка на границе карты.
     *
     * @param cell клетка
     * @param rows строки карты
     * @param cols столбцы карты
     * @return true для краевых клеток
     */
    private static boolean isEdge(MapCell cell, int rows, int cols) {
        return cell.row == 0 || cell.row == rows - 1 ||
                cell.col == 0 || cell.col == cols - 1;
    }

    /**
     * Выбирает клетку под строение с смещением к краям (70% краевых).
     *
     * @param random     генератор случайных чисел
     * @param edgeCells  свободные краевые клетки
     * @param innerCells свободные внутренние клетки
     * @return клетка под строение или null, если свободных нет
     */
    private static MapCell pickModifierCell(Random random, List<MapCell> edgeCells, List<MapCell> innerCells) {
        List<MapCell> pool = !edgeCells.isEmpty() &&
                (innerCells.isEmpty() || random.nextInt(100) < 70)
                ? edgeCells
                : innerCells;

        if (pool.isEmpty()) {
            pool = edgeCells.isEmpty() ? innerCells : edgeCells;
        }

        if (pool.isEmpty()) {
            return null;
        }

        return pool.remove(random.nextInt(pool.size()));
    }
}
