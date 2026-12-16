package ru.course.ricegame.model;

import java.util.ArrayList;
import java.util.List;

public class GameMap {

    public int rows;
    public int cols;

    public MapCell[][] cells;

    public GameMap() {
    }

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

    public MapCell getCell(int row, int col) {
        return cells[row][col];
    }

    public List<MapCell> getAllCells() {
        List<MapCell> result = new ArrayList<>();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                result.add(cells[r][c]);
            }
        }

        return result;
    }

    public List<MapCell> getNeighbors(MapCell cell) {
        List<MapCell> result = new ArrayList<>();

        int[][] directions = {
                {-1, 0},
                {1, 0},
                {0, -1},
                {0, 1}
        };

        for (int[] d : directions) {
            int r = cell.row + d[0];
            int c = cell.col + d[1];

            if (r >= 0 && r < rows && c >= 0 && c < cols) {
                result.add(cells[r][c]);
            }
        }

        return result;
    }

    public int countTerritories(Owner owner) {
        int count = 0;

        for (MapCell cell : getAllCells()) {
            if (cell.owner == owner) {
                count++;
            }
        }

        return count;
    }

    public boolean isAdjacentToOwned(MapCell target, Owner owner) {
        for (MapCell neighbor : getNeighbors(target)) {
            if (neighbor.owner == owner) {
                return true;
            }
        }

        return false;
    }

    public List<MapCell> getAvailableTargets(Owner owner) {
        List<MapCell> targets = new ArrayList<>();

        for (MapCell cell : getAllCells()) {
            if (cell.owner == owner) {
                continue;
            }

            if (isAdjacentToOwned(cell, owner)) {
                targets.add(cell);
            }
        }

        return targets;
    }
}