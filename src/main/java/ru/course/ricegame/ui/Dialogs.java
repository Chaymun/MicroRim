package ru.course.ricegame.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.VictoryService;

/**
 * Диалоги приложения в тёмной теме: правила, итоги партии, ошибки и подтверждение смены сложности.
 */
public final class Dialogs {

    /**
     * Закрытый конструктор: класс содержит только статические методы диалогов.
     */
    private Dialogs() {
    }

    /**
     * URL таблицы стилей тёмной темы для сцен и диалогов.
     *
     * @return внешний адрес /css/style.css
     */
    public static String stylesheet() {
        return Dialogs.class.getResource("/css/style.css").toExternalForm();
    }

    /**
     * Подключает тёмную тему к диалогу Alert (он не наследует стили сцены).
     *
     * @param alert диалог
     */
    public static void applyTheme(Alert alert) {
        alert.getDialogPane().getStylesheets().add(stylesheet());
    }

    /**
     * Показывает модальное окно ошибки.
     *
     * @param owner   окно-владелец (может быть null)
     * @param message текст ошибки
     */
    public static void showError(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText("Ошибка");
        alert.initOwner(owner);
        applyTheme(alert);
        alert.showAndWait();
    }

    /**
     * Спрашивает подтверждение смены сложности (текущая партия будет потеряна).
     *
     * @param owner      окно-владелец
     * @param difficulty выбранный уровень
     * @return true, если пользователь подтвердил новую игру
     */
    public static boolean confirmDifficulty(Window owner, Difficulty difficulty) {
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Начать новую игру на уровне «" + difficulty.displayName +
                        "\"?\nТекущая партия будет потеряна.\n\n" + difficulty.effectsText(),
                ButtonType.OK, ButtonType.CANCEL
        );
        confirm.setTitle("Смена сложности");
        confirm.setHeaderText("Уровень: " + difficulty.displayName);
        confirm.initOwner(owner);
        applyTheme(confirm);

        return confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    /**
     * Открывает небольшое прокручиваемое окно правил игры.
     *
     * @param owner окно-владелец
     * @param state состояние партии (сложность и порог победы)
     */
    public static void showRules(Window owner, GameState state) {
        TextArea text = new TextArea(rulesText(state));
        text.setEditable(false);
        text.setWrapText(true);
        text.getStyleClass().add("rules-area");

        BorderPane pane = new BorderPane(text);
        pane.setPadding(new Insets(10));

        Scene scene = new Scene(pane, 560, 460);
        scene.getStylesheets().add(stylesheet());

        Stage dialog = new Stage();
        dialog.setTitle("Правила игры");
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initOwner(owner);
        dialog.setScene(scene);
        dialog.show();
    }

    /**
     * Показывает итог партии: поздравление с победой, поражение или ничью.
     *
     * @param owner окно-владелец
     * @param state завершённое состояние партии
     */
    public static void showEnd(Window owner, GameState state) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(endTitle(state));
        alert.setHeaderText(endHeader(state));
        alert.setContentText(endContent(state));
        alert.initOwner(owner);
        applyTheme(alert);
        alert.showAndWait();
    }

    /**
     * Заголовок окна итога партии.
     *
     * @param state состояние партии
     * @return текст заголовка
     */
    private static String endTitle(GameState state) {
        return switch (state.status) {
            case PLAYER_WIN -> "Победа!";
            case AI_WIN -> "Поражение";
            default -> "Ничья";
        };
    }

    /**
     * Шапка окна итога партии.
     *
     * @param state состояние партии
     * @return текст шапки
     */
    private static String endHeader(GameState state) {
        return switch (state.status) {
            case PLAYER_WIN -> "Поздравляем! Вы победили!";
            case AI_WIN -> "Победил компьютер";
            default -> "Ничья";
        };
    }

    /**
     * Текст итога: причина победы или поражения и длительность партии.
     *
     * @param state состояние партии
     * @return текст сообщения
     */
    private static String endContent(GameState state) {
        int owned = state.map.countTerritories(Owner.PLAYER);
        int enemyCells = state.map.countTerritories(Owner.AI);
        int required = VictoryService.requiredTerritory(state.map);

        return switch (state.status) {
            case PLAYER_WIN -> (enemyCells == 0
                    ? "Вы захватили все клетки противника — полное уничтожение!"
                    : "Вы контролируете " + owned + " из " + required + " клеток (50% поля).") +
                    "\nПобеда достигнута на " + state.day + "-й день.";
            case AI_WIN -> (owned == 0
                    ? "Компьютер захватил все ваши клетки."
                    : "Компьютер первым взял под контроль 50% поля.") +
                    "\nИгра продлилась " + state.day + " дней. Попробуйте ещё раз!";
            default -> "Обе стороны одновременно достигли порога победы.";
        };
    }

    /**
     * Компактный текст правил: сложность, цель, действия, индикаторы и каталог строений.
     *
     * @param state состояние партии
     * @return текст правил для окна
     */
    private static String rulesText(GameState state) {
        int required = VictoryService.requiredTerritory(state.map);
        Difficulty difficulty = state.difficulty;

        StringBuilder modifiers = new StringBuilder();
        for (CellModifier modifier : CellModifier.values()) {
            modifiers.append("• ").append(modifier.displayName).append(": ")
                    .append(modifier.description).append('\n');
        }

        return "Сложность: " + difficulty.displayName + "\n" + difficulty.effectsText() + "\n\n" +
                "Цель: первым захватить " + required + " клеток (50% поля)\n" +
                "или все клетки противника.\n" +
                "1 день = ваше действие + ход компьютера + конец дня.\n" +
                "Рис растёт только на политых полях — клетках без дома.\n" +
                "Лимиты накопления: вода " + GameConfig.BAR_MAX_WATER +
                ", рис " + GameConfig.BAR_MAX_RICE + "; крестьяне — по вместимости.\n\n" +
                "Действия (ПКМ по клетке):\n" +
                "• Набрать воды: +" + difficulty.gatherWaterAmount + ".\n" +
                "• Полить клетку: −" + GameConfig.WATER_RICE_COST +
                " воды, полив " + difficulty.wateringDays + " дн.\n" +
                "• Построить дом: −" + GameConfig.BUILD_HOUSE_RICE_COST + " риса, −" +
                GameConfig.BUILD_HOUSE_WATER_COST + " воды, −" +
                GameConfig.BUILD_HOUSE_PEASANT_COST + " крестьянин.\n" +
                "• Укрепить клетку: до " + GameConfig.FORT_MAX_LEVEL + " уровней, каждый +" +
                GameConfig.FORT_DEFENSE_BONUS + " крестьян врагу при захвате.\n" +
                "• Освоить территорию: крестьяне по числу на клетке + рис (крестьяне ×" +
                GameConfig.EXPANSION_RICE_COST + ");\n" +
                "  клетка врага стоит ×" + GameConfig.ENEMY_CAPTURE_MULTIPLIER +
                "; при неудаче −1 крестьянин;\n" +
                "  каждое освоение навсегда −" + GameConfig.EXPANSION_CAPACITY_PENALTY +
                " к лимиту крестьян.\n" +
                "• Пропустить ход.\n\n" +
                "Индикаторы: верх-лево — владелец или цена освоения; P+n — укрепление;\n" +
                "верх-право — картинка дома; низ-право — плодородность; низ-лево — дни полива;\n" +
                "центр — картинка строения.\n\n" +
                "Строения и модификаторы (на карте лишь часть, чаще у краёв):\n" +
                modifiers;
    }
}
