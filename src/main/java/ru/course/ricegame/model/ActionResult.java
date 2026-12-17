package ru.course.ricegame.model;

/**
 * Результат действия игрока или компьютера: успех, потрачен ли ход и текст для журнала.
 */
public class ActionResult {

    public boolean success;
    public boolean turnConsumed;
    public String message;

    /**
     * Создаёт результат действия.
     *
     * @param success     выполнено ли действие
     * @param turnConsumed завершает ли действие день (ход)
     * @param message     текст сообщения для журнала
     */
    public ActionResult(boolean success, boolean turnConsumed, String message) {
        this.success = success;
        this.turnConsumed = turnConsumed;
        this.message = message;
    }

    /**
     * Успешное действие, завершающее ход.
     *
     * @param message текст сообщения
     * @return результат с success=true и turnConsumed=true
     */
    public static ActionResult ok(String message) {
        return new ActionResult(true, true, message);
    }

    /**
     * Некорректное действие: ход не тратится, день не завершается.
     *
     * @param message причина отказа
     * @return результат с success=false и turnConsumed=false
     */
    public static ActionResult invalid(String message) {
        return new ActionResult(false, false, message);
    }

    /**
     * Неудачная попытка (например, не хватило крестьян): ход потрачен.
     *
     * @param message описание неудачи
     * @return результат с success=false и turnConsumed=true
     */
    public static ActionResult failedAttempt(String message) {
        return new ActionResult(false, true, message);
    }
}
