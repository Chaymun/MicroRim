package ru.course.ricegame.model;

public class MapCell {

    public int row;
    public int col;

    public int requiredPeasants;

    public Owner owner = Owner.NONE;

    public MapCell() {
    }

    public MapCell(int row, int col, int requiredPeasants) {
        this.row = row;
        this.col = col;
        this.requiredPeasants = requiredPeasants;
    }
}