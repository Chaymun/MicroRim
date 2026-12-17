package ru.course.ricegame.ui;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.service.EconomyService;
import ru.course.ricegame.service.VictoryService;

/**
 * Правая панель: состояние партии, легенда индикаторов и журнал событий.
 */
public class SidePanel {

    private final TextArea infoArea = new TextArea();
    private final TextArea logArea = new TextArea();
    private final VBox root = new VBox(8);

    /**
     * Собирает правую панель с состоянием, легендой и журналом.
     */
    public SidePanel() {
        infoArea.setEditable(false);
        infoArea.setPrefRowCount(10);

        logArea.setEditable(false);
        logArea.setPrefRowCount(10);

        Label stateTitle = new Label("Состояние игры");
        stateTitle.getStyleClass().add("section-title");

        Label logTitle = new Label("Журнал");
        logTitle.getStyleClass().add("section-title");

        root.getChildren().addAll(stateTitle, infoArea, legend(), logTitle, logArea);
        root.setPadding(new Insets(8));
        VBox.setVgrow(logArea, Priority.ALWAYS);
    }

    /**
     * Корневой узел правой панели.
     *
     * @return VBox панели
     */
    public Parent getRoot() {
        return root;
    }

    /**
     * Обновляет текстовое состояние партии по обеим сторонам.
     *
     * @param state состояние партии
     */
    public void updateInfo(GameState state) {
        int required = VictoryService.requiredTerritory(state.map);

        StringBuilder sb = new StringBuilder();
        sb.append("День: ").append(state.day).append('\n');
        sb.append("Сложность: ").append(state.difficulty.displayName).append('\n');
        sb.append("Статус: ").append(statusText(state.status)).append('\n');
        sb.append("Для победы нужно: ").append(required).append(" территорий").append('\n');
        sb.append('\n');

        sb.append("Игрок:").append('\n');
        appendPlayerInfo(sb, state.player, Owner.PLAYER, state.map);
        sb.append('\n');

        sb.append("Компьютер:").append('\n');
        appendPlayerInfo(sb, state.ai, Owner.AI, state.map);

        infoArea.setText(sb.toString());
    }

    /**
     * Добавляет строку в журнал событий.
     *
     * @param message текст события
     */
    public void log(String message) {
        logArea.appendText(message + "\n");
    }

    /**
     * Сворачиваемая легенда индикаторов клеток.
     *
     * @return TitledPane легенды
     */
    private TitledPane legend() {
        VBox content = new VBox(
                4,
                new Label("Верх-лево: владелец (P/AI) или цена освоения"),
                new Label("P+n / AI+n — уровень укрепления (+2 к цене захвата врагу за уровень)"),
                new Label("Картинка дома (верх-право)"),
                legendLabel("Плодородность (низ-право)", "legend-green"),
                legendLabel("Дни полива (низ-лево)", "legend-blue"),
                new Label("Картинка строения (центр)")
        );
        content.setPadding(new Insets(6));

        TitledPane pane = new TitledPane("Обозначения на клетках", content);
        pane.setExpanded(false);
        pane.setAnimated(false);
        return pane;
    }

    /**
     * Строка легенды с цветным стилем.
     *
     * @param text       текст строки
     * @param styleClass CSS-класс цвета
     * @return Label легенды
     */
    private Label legendLabel(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    /**
     * Блок показателей одной стороны для панели состояния.
     *
     * @param sb     накопитель текста
     * @param player сторона
     * @param owner  владелец территорий
     * @param map    игровое поле
     */
    private void appendPlayerInfo(StringBuilder sb, Player player, Owner owner, GameMap map) {
        sb.append("Вода: ").append(player.water).append('\n');
        sb.append("Рис: ").append(player.rice).append('\n');
        sb.append("Прирост риса/день: ").append(EconomyService.dailyRiceGrowth(player, map)).append('\n');
        sb.append("Крестьяне: ").append(player.peasants).append(" / ")
                .append(EconomyService.capacity(player, map)).append('\n');
        sb.append("Штраф за земли: −").append(player.capacityPenalty).append('\n');
        sb.append("Дома: ").append(player.houses).append('\n');
        sb.append("Территории: ").append(map.countTerritories(owner)).append('\n');
        sb.append("Поля: ").append(map.countTerritories(owner) - player.houses).append('\n');
        sb.append("Плодородность: ").append(map.totalFertility(owner)).append('\n');
        sb.append("Полито клеток: ").append(map.countWateredCells(owner)).append('\n');
        sb.append("Строения: ").append(map.countStructures(owner)).append('\n');
        sb.append("Укреплений: ").append(map.countFortified(owner)).append('\n');
        sb.append("Доп. ход: ").append(player.extraMoves > 0 ? "готов" : "нет").append('\n');
    }

    /**
     * Русское название статуса партии.
     *
     * @param status статус
     * @return текст статуса
     */
    private String statusText(GameStatus status) {
        return switch (status) {
            case RUNNING -> "Игра идёт";
            case PLAYER_WIN -> "Победа игрока";
            case AI_WIN -> "Победа компьютера";
            case DRAW -> "Ничья";
        };
    }
}
