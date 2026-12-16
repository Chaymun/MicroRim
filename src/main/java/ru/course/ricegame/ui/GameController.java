package ru.course.ricegame.ui;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import ru.course.ricegame.model.ActionResult;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;
import ru.course.ricegame.model.PlayerSnapshot;
import ru.course.ricegame.service.GameEngine;
import ru.course.ricegame.service.SaveLoadService;
import ru.course.ricegame.service.VictoryService;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class GameController {

    private final GameEngine engine = new GameEngine();
    private final SaveLoadService saveLoadService = new SaveLoadService();

    private final BorderPane root = new BorderPane();
    private final BorderPane mapContainer = new BorderPane();

    private GridPane mapGrid;

    private final Map<MapCell, Button> cellButtons = new HashMap<>();

    private MapCell selectedCell;

    private final TextArea infoArea = new TextArea();
    private final TextArea logArea = new TextArea();

    private final LineChart<Number, Number> waterChart = createChart("Вода");
    private final LineChart<Number, Number> riceChart = createChart("Рис");
    private final LineChart<Number, Number> ricePoolChart = createChart("Рост риса");
    private final LineChart<Number, Number> peasantsChart = createChart("Крестьяне");
    private final LineChart<Number, Number> housesChart = createChart("Дома");
    private final LineChart<Number, Number> territoriesChart = createChart("Территории");

    public GameController() {
        engine.newGame();

        buildUi();
        buildMapGrid();
        updateAll();

        log("Новая игра начата");
    }

    public Parent getRoot() {
        return root;
    }

    private void buildUi() {
        infoArea.setEditable(false);
        infoArea.setPrefRowCount(10);

        logArea.setEditable(false);
        logArea.setPrefRowCount(10);

        root.setTop(createTopBar());

        SplitPane center = new SplitPane();
        center.getItems().addAll(mapContainer, createRightPanel());
        center.setDividerPositions(0.7);

        root.setCenter(center);
        root.setBottom(createChartTabs());
    }

    private HBox createTopBar() {
        Button newGameButton = new Button("Новая игра");
        Button gatherWaterButton = new Button("Набрать воды");
        Button waterRiceButton = new Button("Полить рис");
        Button buildHouseButton = new Button("Построить дом");
        Button expandButton = new Button("Освоить территорию");
        Button skipButton = new Button("Пропустить ход");
        Button saveButton = new Button("Сохранить");
        Button loadButton = new Button("Загрузить");

        newGameButton.setOnAction(e -> {
            engine.newGame();
            selectedCell = null;
            buildMapGrid();
            updateAll();
            log("Начата новая игра");
        });

        gatherWaterButton.setOnAction(e -> doAction(ActionType.GATHER_WATER));
        waterRiceButton.setOnAction(e -> doAction(ActionType.WATER_RICE));
        buildHouseButton.setOnAction(e -> doAction(ActionType.BUILD_HOUSE));
        expandButton.setOnAction(e -> doAction(ActionType.EXPAND));
        skipButton.setOnAction(e -> doAction(ActionType.SKIP));

        saveButton.setOnAction(e -> saveGame());
        loadButton.setOnAction(e -> loadGame());

        HBox box = new HBox(
                8,
                newGameButton,
                gatherWaterButton,
                waterRiceButton,
                buildHouseButton,
                expandButton,
                skipButton,
                saveButton,
                loadButton
        );

        box.setPadding(new Insets(8));

        return box;
    }

    private VBox createRightPanel() {
        VBox box = new VBox(
                8,
                new Label("Состояние игры"),
                infoArea,
                new Label("Журнал"),
                logArea
        );

        box.setPadding(new Insets(8));

        VBox.setVgrow(logArea, Priority.ALWAYS);

        return box;
    }

    private TabPane createChartTabs() {
        TabPane tabs = new TabPane();

        Tab waterTab = new Tab("Вода", waterChart);
        Tab riceTab = new Tab("Рис", riceChart);
        Tab ricePoolTab = new Tab("Рост риса", ricePoolChart);
        Tab peasantsTab = new Tab("Крестьяне", peasantsChart);
        Tab housesTab = new Tab("Дома", housesChart);
        Tab territoriesTab = new Tab("Территории", territoriesChart);

        waterTab.setClosable(false);
        riceTab.setClosable(false);
        ricePoolTab.setClosable(false);
        peasantsTab.setClosable(false);
        housesTab.setClosable(false);
        territoriesTab.setClosable(false);

        tabs.getTabs().addAll(
                waterTab,
                riceTab,
                ricePoolTab,
                peasantsTab,
                housesTab,
                territoriesTab
        );

        return tabs;
    }

    private LineChart<Number, Number> createChart(String yLabel) {
        NumberAxis xAxis = new NumberAxis();
        NumberAxis yAxis = new NumberAxis();

        xAxis.setLabel("День");
        xAxis.setForceZeroInRange(false);

        yAxis.setLabel(yLabel);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);

        return chart;
    }

    private void buildMapGrid() {
        cellButtons.clear();

        mapGrid = new GridPane();
        mapGrid.setHgap(2);
        mapGrid.setVgap(2);
        mapGrid.setPadding(new Insets(8));

        GameMap map = engine.getState().map;

        for (int r = 0; r < map.rows; r++) {
            for (int c = 0; c < map.cols; c++) {
                MapCell cell = map.getCell(r, c);

                Button button = new Button();
                button.setPrefSize(48, 48);

                button.setOnAction(e -> {
                    selectedCell = cell;
                    updateMap();
                });

                cellButtons.put(cell, button);
                mapGrid.add(button, c, r);
            }
        }

        ScrollPane scrollPane = new ScrollPane(mapGrid);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        mapContainer.setCenter(scrollPane);
    }

    private void updateAll() {
        updateInfo();
        updateMap();
        updateCharts();
    }

    private void updateInfo() {
        GameState state = engine.getState();

        int required = VictoryService.requiredTerritory(state.map);

        StringBuilder sb = new StringBuilder();

        sb.append("День: ").append(state.day).append('\n');
        sb.append("Статус: ").append(statusText(state.status)).append('\n');
        sb.append("Для победы нужно: ").append(required).append(" территорий").append('\n');
        sb.append('\n');

        sb.append("Игрок:").append('\n');
        appendPlayerInfo(sb, state.player, Owner.PLAYER);

        sb.append('\n');

        sb.append("Компьютер:").append('\n');
        appendPlayerInfo(sb, state.ai, Owner.AI);

        infoArea.setText(sb.toString());
    }

    private void appendPlayerInfo(StringBuilder sb, Player player, Owner owner) {
        GameMap map = engine.getState().map;

        sb.append("Вода: ").append(player.water).append('\n');
        sb.append("Рис: ").append(player.rice).append('\n');
        sb.append("Рост риса: ").append(player.ricePool).append('\n');
        sb.append("Крестьяне: ").append(player.peasants).append('\n');
        sb.append("Дома: ").append(player.houses).append('\n');
        sb.append("Территории: ").append(map.countTerritories(owner)).append('\n');
        sb.append("Рис полит: ").append(player.riceWatered ? "да" : "нет").append('\n');
    }

    private void updateMap() {
        GameMap map = engine.getState().map;
        List<MapCell> targets = map.getAvailableTargets(Owner.PLAYER);

        for (Map.Entry<MapCell, Button> entry : cellButtons.entrySet()) {
            MapCell cell = entry.getKey();
            Button button = entry.getValue();

            String background;

            if (cell.owner == Owner.PLAYER) {
                background = "#b9f6ca";
            } else if (cell.owner == Owner.AI) {
                background = "#ffb3b3";
            } else {
                background = "#ffffff";
            }

            if (targets.contains(cell)) {
                background = "#fff3b0";
            }

            String borderColor = cell.equals(selectedCell) ? "#0066ff" : "#999999";
            int borderWidth = cell.equals(selectedCell) ? 3 : 1;

            button.setStyle(
                    "-fx-background-color: " + background + ";" +
                    "-fx-border-color: " + borderColor + ";" +
                    "-fx-border-width: " + borderWidth + ";"
            );

            if (cell.owner == Owner.NONE) {
                button.setText(String.valueOf(cell.requiredPeasants));
            } else if (cell.owner == Owner.PLAYER) {
                button.setText("P");
            } else {
                button.setText("AI");
            }
        }
    }

    private void updateCharts() {
        fillChart(waterChart, snapshot -> snapshot.water);
        fillChart(riceChart, snapshot -> snapshot.rice);
        fillChart(ricePoolChart, snapshot -> snapshot.ricePool);
        fillChart(peasantsChart, snapshot -> snapshot.peasants);
        fillChart(housesChart, snapshot -> snapshot.houses);
        fillChart(territoriesChart, snapshot -> snapshot.territories);
    }

    private void fillChart(
            LineChart<Number, Number> chart,
            Function<PlayerSnapshot, Number> extractor
    ) {
        chart.getData().clear();

        XYChart.Series<Number, Number> playerSeries = new XYChart.Series<>();
        playerSeries.setName("Игрок");

        for (PlayerSnapshot snapshot : engine.getState().player.history) {
            playerSeries.getData().add(
                    new XYChart.Data<>(snapshot.day, extractor.apply(snapshot))
            );
        }

        XYChart.Series<Number, Number> aiSeries = new XYChart.Series<>();
        aiSeries.setName("Компьютер");

        for (PlayerSnapshot snapshot : engine.getState().ai.history) {
            aiSeries.getData().add(
                    new XYChart.Data<>(snapshot.day, extractor.apply(snapshot))
            );
        }

        chart.getData().addAll(playerSeries, aiSeries);
    }

    private void doAction(ActionType action) {
        ActionResult result = engine.performPlayerAction(action, selectedCell);

        log(result.message);

        selectedCell = null;

        updateAll();
    }

    private void saveGame() {
        if (root.getScene() == null) {
            return;
        }

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Сохранить игру");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("JSON files", "*.json")
        );

        File file = fileChooser.showSaveDialog(root.getScene().getWindow());

        if (file == null) {
            return;
        }

        try {
            saveLoadService.save(engine.getState(), file);
            log("Игра сохранена: " + file.getName());
        } catch (IOException ex) {
            showError(ex);
        }
    }

    private void loadGame() {
        if (root.getScene() == null) {
            return;
        }

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Загрузить игру");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("JSON files", "*.json")
        );

        File file = fileChooser.showOpenDialog(root.getScene().getWindow());

        if (file == null) {
            return;
        }

        try {
            GameState loaded = saveLoadService.load(file);
            engine.setState(loaded);

            selectedCell = null;

            buildMapGrid();
            updateAll();

            log("Игра загружена: " + file.getName());
        } catch (IOException ex) {
            showError(ex);
        }
    }

    private void log(String message) {
        int day = engine.getState() == null ? 0 : engine.getState().day;

        logArea.appendText("День " + day + ": " + message + "\n");
    }

    private void showError(Exception ex) {
        Alert alert = new Alert(
                Alert.AlertType.ERROR,
                ex.getMessage()
        );

        alert.setHeaderText("Ошибка");
        alert.showAndWait();
    }

    private String statusText(GameStatus status) {
        return switch (status) {
            case RUNNING -> "Игра идёт";
            case PLAYER_WIN -> "Победа игрока";
            case AI_WIN -> "Победа компьютера";
            case DRAW -> "Ничья";
        };
    }
}