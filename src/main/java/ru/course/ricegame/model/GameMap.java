package ru.course.ricegame.model;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Игровое поле: сетка клеток и запросы к ней (соседи, территории, цели освоения).
 */
public class GameMap {

    public int rows;
    public int cols;

    public MapCell[][] cells;

    /**
     * Пустое поле для десериализации JSON.
     */
    public GameMap() {
    }

    /**
     * Создаёт поле заданного размера с ничейными клетками.
     *
     * @param rows число строк
     * @param cols число столбцов
     */
    public GameMap(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.cells = new MapCell[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                cells[r][c] = new MapCell(r, c, 0);
            }
        }
    }

    /**
     * Возвращает клетку по координатам.
     *
     * @param row строка
     * @param col столбец
     * @return клетка поля
     */
    public MapCell getCell(int row, int col) {
        return cells[row][col];
    }

    /**
     * Все клетки поля одной строкой списка.
     *
     * @return список всех клеток
     */
    public List<MapCell> getAllCells() {
        return streamCells().collect(Collectors.toList());
    }

    /**
     * Соседние клетки по вертикали и горизонтали (без диагоналей).
     *
     * @param cell исходная клетка
     * @return список соседей в границах поля
     */
    public List<MapCell> getNeighbors(MapCell cell) {
        int[][] directions = {
                {-1, 0},
                {1, 0},
                {0, -1},
                {0, 1}
        };

        return Arrays.stream(directions)
                .map(d -> new int[]{cell.row + d[0], cell.col + d[1]})
                .filter(rc -> rc[0] >= 0 && rc[0] < rows && rc[1] >= 0 && rc[1] < cols)
                .map(rc -> cells[rc[0]][rc[1]])
                .collect(Collectors.toList());
    }

    /**
     * Число клеток, принадлежащих стороне.
     *
     * @param owner владелец
     * @return количество территорий
     */
    public int countTerritories(Owner owner) {
        return (int) streamCells().filter(cell -> cell.owner == owner).count();
    }

    /**
     * Суммарная плодородность клеток стороны.
     *
     * @param owner владелец
     * @return сумма плодородности
     */
    public int totalFertility(Owner owner) {
        return streamCells()
                .filter(cell -> cell.owner == owner)
                .mapToInt(cell -> cell.fertility)
                .sum();
    }

    /**
     * Число политых клеток стороны.
     *
     * @param owner владелец
     * @return количество клеток с активным поливом
     */
    public int countWateredCells(Owner owner) {
        return (int) streamCells()
                .filter(cell -> cell.owner == owner && cell.wateredDays > 0)
                .count();
    }

    /**
     * Число клеток стороны с указанным модификатором.
     *
     * @param owner    владелец
     * @param modifier искомый модификатор
     * @return количество совпадений
     */
    public int countModifier(Owner owner, CellModifier modifier) {
        return (int) streamCells()
                .filter(cell -> cell.owner == owner && cell.modifier == modifier)
                .count();
    }

    /**
     * Число клеток стороны с любым строением-модификатором.
     *
     * @param owner владелец
     * @return количество строений
     */
    public int countStructures(Owner owner) {
        return (int) streamCells()
                .filter(cell -> cell.owner == owner && cell.modifier != null)
                .count();
    }

    /**
     * Число укреплённых клеток стороны.
     *
     * @param owner владелец
     * @return количество клеток с уровнем укрепления выше нуля
     */
    public int countFortified(Owner owner) {
        return (int) streamCells()
                .filter(cell -> cell.owner == owner && cell.fortLevel > 0)
                .count();
    }

    /**
     * Проверяет, граничит ли клетка с территорией стороны.
     *
     * @param target проверяемая клетка
     * @param owner  владелец соседних клеток
     * @return true, если есть общий сосед-владелец
     */
    public boolean isAdjacentToOwned(MapCell target, Owner owner) {
        return getNeighbors(target).stream().anyMatch(neighbor -> neighbor.owner == owner);
    }

    /**
     * Клетки, доступные стороне для освоения: не свои и соседние со своими.
     *
     * @param owner атакующая сторона
     * @return список целей освоения
     */
    public List<MapCell> getAvailableTargets(Owner owner) {
        return streamCells()
                .filter(cell -> cell.owner != owner)
                .filter(cell -> isAdjacentToOwned(cell, owner))
                .collect(Collectors.toList());
    }

    /**
     * Поток всех клеток поля для запросов StreamAPI.
     *
     * @return поток клеток
     */
    private Stream<MapCell> streamCells() {
        return Arrays.stream(cells).flatMap(Arrays::stream);
    }
}
