package ru.course.ricegame.model;

/**
 * Клетка поля: владелец, цена освоения, плодородность, дом, укрепление, полив и модификатор.
 */
public class MapCell {

    public int row;
    public int col;

    public int requiredPeasants;

    public int fertility = 1;

    public boolean house;

    public int fortLevel;

    public int wateredDays;

    public CellModifier modifier;

    public Owner owner = Owner.NONE;

    /**
     * Пустая клетка для десериализации JSON.
     */
    public MapCell() {
    }

    /**
     * Создаёт клетку с заданной ценой освоения.
     *
     * @param row             строка на карте
     * @param col             столбец на карте
     * @param requiredPeasants сколько крестьян нужно для освоения
     */
    public MapCell(int row, int col, int requiredPeasants) {
        this.row = row;
        this.col = col;
        this.requiredPeasants = requiredPeasants;
    }
}
