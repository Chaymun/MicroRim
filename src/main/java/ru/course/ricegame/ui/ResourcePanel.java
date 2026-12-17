package ru.course.ricegame.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.service.EconomyService;

/**
 * Панель ресурсов обеих сторон: полоски воды, риса, крестьян и счётчик домов.
 */
public class ResourcePanel {

    private final ProgressBar playerWaterBar = createResourceBar("#2196f3");
    private final ProgressBar playerRiceBar = createResourceBar("#8bc34a");
    private final ProgressBar playerPeasantsBar = createResourceBar("#ff9800");
    private final ProgressBar aiWaterBar = createResourceBar("#2196f3");
    private final ProgressBar aiRiceBar = createResourceBar("#8bc34a");
    private final ProgressBar aiPeasantsBar = createResourceBar("#ff9800");

    private final Label playerWaterValue = new Label();
    private final Label playerRiceValue = new Label();
    private final Label playerPeasantsValue = new Label();
    private final Label aiWaterValue = new Label();
    private final Label aiRiceValue = new Label();
    private final Label aiPeasantsValue = new Label();

    private final Label playerHousesValue = new Label();
    private final Label aiHousesValue = new Label();

    private final HBox root = new HBox(12);

    /**
     * Собирает карточки ресурсов игрока и компьютера.
     */
    public ResourcePanel() {
        VBox playerBox = new VBox(
                4,
                cardTitle("Игрок"),
                barRow("Вода", playerWaterBar, playerWaterValue,
                        "Вода: полив полей и постройка домов. Сбор зависит от сложности"),
                barRow("Рис", playerRiceBar, playerRiceValue,
                        "Рис: постройка домов, производство крестьян и освоение земель"),
                barRow("Крестьяне", playerPeasantsBar, playerPeasantsValue,
                        "Крестьяне: осваивают земли и строят. Лимит зависит от домов и штрафа за земли"),
                countRow("Дома", playerHousesValue)
        );
        playerBox.getStyleClass().add("resource-card");

        VBox aiBox = new VBox(
                4,
                cardTitle("Компьютер"),
                barRow("Вода", aiWaterBar, aiWaterValue, "Вода: полив полей и постройка домов"),
                barRow("Рис", aiRiceBar, aiRiceValue,
                        "Рис: постройка домов, производство крестьян и освоение земель"),
                barRow("Крестьяне", aiPeasantsBar, aiPeasantsValue, "Крестьяне: осваивают земли и строят"),
                countRow("Дома", aiHousesValue)
        );
        aiBox.getStyleClass().add("resource-card");

        root.getChildren().addAll(playerBox, aiBox);
        root.setPadding(new Insets(8));
        root.setAlignment(Pos.CENTER_LEFT);
    }

    /**
     * Корневой узел панели ресурсов.
     *
     * @return HBox с карточками сторон
     */
    public Parent getRoot() {
        return root;
    }

    /**
     * Обновляет полоски и счётчики по состоянию партии.
     *
     * @param state состояние партии
     */
    public void update(GameState state) {
        playerHousesValue.setText(String.valueOf(state.player.houses));
        aiHousesValue.setText(String.valueOf(state.ai.houses));

        updatePlayerBars(state, state.player, playerWaterBar, playerWaterValue,
                playerRiceBar, playerRiceValue, playerPeasantsBar, playerPeasantsValue);
        updatePlayerBars(state, state.ai, aiWaterBar, aiWaterValue,
                aiRiceBar, aiRiceValue, aiPeasantsBar, aiPeasantsValue);
    }

    /**
     * Обновляет три полоски стороны: вода, рис, крестьяне относительно лимита.
     *
     * @param state         состояние партии
     * @param player        сторона
     * @param waterBar      полоска воды
     * @param waterValue    подпись воды
     * @param riceBar       полоска риса
     * @param riceValue     подпись риса
     * @param peasantsBar   полоска крестьян
     * @param peasantsValue подпись крестьян
     */
    private void updatePlayerBars(
            GameState state,
            Player player,
            ProgressBar waterBar, Label waterValue,
            ProgressBar riceBar, Label riceValue,
            ProgressBar peasantsBar, Label peasantsValue
    ) {
        waterBar.setProgress(Math.min(1.0, player.water / (double) GameConfig.BAR_MAX_WATER));
        waterValue.setText(player.water + " / " + GameConfig.BAR_MAX_WATER);

        riceBar.setProgress(Math.min(1.0, player.rice / (double) GameConfig.BAR_MAX_RICE));
        riceValue.setText(player.rice + " / " + GameConfig.BAR_MAX_RICE);

        int capacity = EconomyService.capacity(player, state.map);
        peasantsBar.setProgress(Math.min(1.0, player.peasants / (double) capacity));
        peasantsValue.setText(player.peasants + " / " + capacity);
    }

    /**
     * Полоска ресурса заданного цвета.
     *
     * @param color цвет акцента полоски
     * @return ProgressBar
     */
    private ProgressBar createResourceBar(String color) {
        ProgressBar bar = new ProgressBar(0);
        bar.setPrefWidth(180);
        bar.setStyle("-fx-accent: " + color + ";");
        return bar;
    }

    /**
     * Строка «название — полоска — значение» с подсказкой.
     *
     * @param name       название ресурса
     * @param bar        полоска
     * @param valueLabel подпись значения
     * @param tooltip    текст подсказки
     * @return HBox строки
     */
    private HBox barRow(String name, ProgressBar bar, Label valueLabel, String tooltip) {
        Label nameLabel = new Label(name);
        nameLabel.setPrefWidth(80);
        nameLabel.setTooltip(new Tooltip(tooltip));
        bar.setTooltip(new Tooltip(tooltip));

        HBox row = new HBox(8, nameLabel, bar, valueLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Строка «название — число» без полоски.
     *
     * @param name       название показателя
     * @param valueLabel подпись значения
     * @return HBox строки
     */
    private HBox countRow(String name, Label valueLabel) {
        Label nameLabel = new Label(name);
        nameLabel.setPrefWidth(80);

        HBox row = new HBox(8, nameLabel, valueLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Заголовок карточки стороны.
     *
     * @param text текст заголовка
     * @return Label со стилем card-title
     */
    private Label cardTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("card-title");
        return label;
    }
}
