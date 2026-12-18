package ru.course.ricegame.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.VictoryService;

import java.util.function.Consumer;

/**
 * Верхняя панель: новая игра, сложность, сохранение/загрузка, день, прогресс победы и правила.
 */
public class TopBar {

    private final HBox root = new HBox(10);
    private final Label dayLabel = new Label();
    private final Label victoryLabel = new Label();
    private final ProgressBar victoryProgress = new ProgressBar(0);
    private final ChoiceBox<Difficulty> difficultyBox = new ChoiceBox<>();

    private Difficulty currentDifficulty = Difficulty.EASY;
    private boolean reverting;

    /**
     * Собирает верхнюю панель с обработчиками кнопок и смены сложности.
     *
     * @param onNewGame    начало новой партии на текущей сложности
     * @param onSave       сохранение партии
     * @param onLoad       загрузка партии
     * @param onRules      открытие окна правил
     * @param onDifficulty подтверждённая смена сложности
     */
    public TopBar(
            Runnable onNewGame,
            Runnable onSave,
            Runnable onLoad,
            Runnable onRules,
            Consumer<Difficulty> onDifficulty
    ) {
        Button newGameButton = new Button("Новая игра");
        newGameButton.getStyleClass().add("primary-button");
        newGameButton.setTooltip(new Tooltip("Начать новую партию: новая карта и стартовые ресурсы"));
        newGameButton.setOnAction(e -> onNewGame.run());

        Button saveButton = new Button("Сохранить");
        saveButton.setTooltip(new Tooltip("Записать текущее состояние игры в JSON-файл"));
        saveButton.setOnAction(e -> onSave.run());

        Button loadButton = new Button("Загрузить");
        loadButton.setTooltip(new Tooltip("Восстановить игру из ранее сохранённого JSON-файла"));
        loadButton.setOnAction(e -> onLoad.run());

        setupDifficultyBox(onDifficulty);

        dayLabel.getStyleClass().add("day-label");
        victoryProgress.setPrefWidth(160);
        victoryProgress.getStyleClass().add("victory-progress");
        victoryLabel.getStyleClass().add("hint");

        VBox progressBox = new VBox(2, victoryLabel, victoryProgress);
        progressBox.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("Действия: ПКМ по клетке");
        hint.getStyleClass().add("hint");

        Button rulesButton = new Button("Правила");
        rulesButton.setTooltip(new Tooltip("Открыть краткие правила игры"));
        rulesButton.setOnAction(e -> onRules.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        root.getChildren().addAll(
                newGameButton, difficultyBox, saveButton, loadButton,
                spacer,
                dayLabel, progressBox, hint, rulesButton
        );
        root.setPadding(new Insets(10));
        root.setAlignment(Pos.CENTER_LEFT);
        root.getStyleClass().add("top-bar");
    }

    /**
     * Корневой узел панели.
     *
     * @return HBox верхней панели
     */
    public Parent getRoot() {
        return root;
    }

    /**
     * Обновляет день, счётчик захвата и прогресс победы.
     *
     * @param state состояние партии
     */
    public void updateStatus(GameState state) {
        int required = VictoryService.requiredTerritory(state.map);
        int owned = state.map.countTerritories(Owner.PLAYER);
        int enemyCells = state.map.countTerritories(Owner.AI);

        dayLabel.setText("День " + state.day);
        victoryLabel.setText("Захват: " + owned + " / " + required + " · у врага: " + enemyCells);
        victoryProgress.setProgress(Math.min(1.0, owned / (double) required));

        currentDifficulty = state.difficulty;
    }

    /**
     * Синхронизирует выпадающий список со сложностью партии без запуска обработчика.
     *
     * @param difficulty сложность партии
     */
    public void syncDifficulty(Difficulty difficulty) {
        reverting = true;
        difficultyBox.setValue(difficulty);
        reverting = false;
        currentDifficulty = difficulty;
    }

    /**
     * Настраивает список сложности с подтверждением смены через диалог.
     *
     * @param onDifficulty обработчик подтверждённой смены
     */
    private void setupDifficultyBox(Consumer<Difficulty> onDifficulty) {
        difficultyBox.getItems().addAll(Difficulty.values());
        difficultyBox.setValue(Difficulty.EASY);
        difficultyBox.setConverter(new StringConverter<>() {
            /**
             * Отображаемое имя уровня сложности в выпадающем списке.
             *
             * @param difficulty уровень сложности
             * @return имя для показа или пустая строка для null
             */
            @Override
            public String toString(Difficulty difficulty) {
                return difficulty == null ? "" : difficulty.displayName;
            }

            /**
             * Восстанавливает уровень сложности по отображаемому имени.
             *
             * @param name имя из выпадающего списка
             * @return уровень сложности или EASY, если имя не распознано
             */
            @Override
            public Difficulty fromString(String name) {
                for (Difficulty difficulty : Difficulty.values()) {
                    if (difficulty.displayName.equals(name)) {
                        return difficulty;
                    }
                }
                return Difficulty.EASY;
            }
        });
        difficultyBox.setTooltip(new Tooltip("Уровень сложности. Смена уровня начинает новую игру"));

        difficultyBox.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (reverting || selected == null || selected == currentDifficulty) {
                return;
            }

            if (Dialogs.confirmDifficulty(window(), selected)) {
                onDifficulty.accept(selected);
            } else {
                reverting = true;
                difficultyBox.setValue(old);
                reverting = false;
            }
        });
    }

    /**
     * Окно-владелец для диалога подтверждения.
     *
     * @return окно сцены панели или null
     */
    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }
}
