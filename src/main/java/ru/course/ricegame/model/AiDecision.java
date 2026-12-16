package ru.course.ricegame.model;

public class AiDecision {

    public ActionType action;
    public MapCell target;

    public AiDecision(ActionType action, MapCell target) {
        this.action = action;
        this.target = target;
    }
}