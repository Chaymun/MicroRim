package ru.course.ricegame.model;

public class ActionResult {

    public boolean success;
    public boolean turnConsumed;
    public String message;

    public ActionResult(boolean success, boolean turnConsumed, String message) {
        this.success = success;
        this.turnConsumed = turnConsumed;
        this.message = message;
    }

    public static ActionResult ok(String message) {
        return new ActionResult(true, true, message);
    }

    public static ActionResult invalid(String message) {
        return new ActionResult(false, false, message);
    }

    public static ActionResult failedAttempt(String message) {
        return new ActionResult(false, true, message);
    }
}