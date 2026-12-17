package ru.course.ricegame.model;

/**
 * Решение компьютера: какое действие и по какой клетке выполнить.
 */
public class AiDecision {

    public ActionType action;
    public MapCell target;

    /**
     * Создаёт решение компьютера.
     *
     * @param action выполняемое действие
     * @param target клетка-цель (null для действий без клетки)
     */
    public AiDecision(ActionType action, MapCell target) {
        this.action = action;
        this.target = target;
    }
}
