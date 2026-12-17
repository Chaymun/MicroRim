package ru.course.ricegame.ui;

import javafx.scene.Parent;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.model.ActionResult;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameState;
import ru.course.ricegame.model.GameStatus;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.service.GameEngine;
import ru.course.ricegame.service.SaveLoadService;

import java.io.File;
import java.io.IOException;

/**
 * Координатор интерфейса: связывает движок, карту, панели и диалоги, ведёт журнал и сохранения.
 */
public class GameController {

    private static final Logger LOG = LogManager.getLogger(GameController.class);

    private final GameEngine engine = new GameEngine();
    private final SaveLoadService saveLoadService = new SaveLoadService();

    private final BorderPane root = new BorderPane();
    private final BorderPane mapContainer = new BorderPane();

    private final MapView mapView = new MapView();
    private final ResourcePanel resourcePanel = new ResourcePanel();
    private final SidePanel sidePanel = new SidePanel();

    private TopBar topBar;
    private CellActionMenu cellMenu;

    private MapCell selectedCell;
    private boolean endDialogShown;

    /**
     * Создаёт контроллер: новая партия, интерфейс и первое обновление.
     */
    public GameController() {
        engine.newGame();

        buildUi();
        rebuildMap();
        updateAll();

        log("Новая игра начата");
    }

    /**
     * Корневой узел всего интерфейса.
     *
     * @return BorderPane приложения
     */
    public Parent getRoot() {
        return root;
    }

    /**
     * Собирает компоновку: верхняя панель, карта с ресурсами и правая панель.
     */
    private void buildUi() {
        topBar = new TopBar(
                () -> startNewGame(engine.getState().difficulty),
                this::saveGame,
                this::loadGame,
                () -> Dialogs.showRules(window(), engine.getState()),
                this::startNewGame
        );

        cellMenu = new CellActionMenu(engine, this::selectCell, this::doAction);

        mapContainer.setTop(resourcePanel.getRoot());
        mapContainer.setCenter(mapView.getRoot());

        SplitPane center = new SplitPane();
        center.getItems().addAll(mapContainer, sidePanel.getRoot());
        center.setDividerPositions(0.7);

        root.setTop(topBar.getRoot());
        root.setCenter(center);
    }

    /**
     * Начинает новую партию на выбранной сложности и перестраивает карту.
     *
     * @param difficulty уровень сложности
     */
    private void startNewGame(Difficulty difficulty) {
        engine.newGame(difficulty);
        selectedCell = null;
        endDialogShown = false;

        rebuildMap();
        topBar.syncDifficulty(difficulty);
        updateAll();

        log("Начата новая игра, сложность: " + difficulty.displayName);
    }

    /**
     * Перестраивает сетку клеток под текущую карту.
     */
    private void rebuildMap() {
        mapView.build(engine.getState().map, this::selectCell, cellMenu::show);
    }

    /**
     * Выделяет клетку и обновляет подсветку карты.
     *
     * @param cell выбранная клетка
     */
    private void selectCell(MapCell cell) {
        selectedCell = cell;
        mapView.update(engine.getState().map, selectedCell);
    }

    /**
     * Обновляет все панели интерфейса и показывает итог партии при завершении.
     */
    private void updateAll() {
        GameState state = engine.getState();

        sidePanel.updateInfo(state);
        mapView.update(state.map, selectedCell);
        resourcePanel.update(state);
        topBar.updateStatus(state);

        if (state.status != GameStatus.RUNNING && !endDialogShown) {
            endDialogShown = true;
            LOG.info("Показ итога партии: {}", state.status);
            Dialogs.showEnd(window(), state);
        }
    }

    /**
     * Выполняет действие игрока по выделенной клетке и пишет результат в журнал.
     *
     * @param action выполняемое действие
     */
    private void doAction(ActionType action) {
        ActionResult result = engine.performPlayerAction(action, selectedCell);

        log(result.message);

        String event = engine.getState().lastEvent;
        if (event != null && !event.isEmpty()) {
            log(event);
        }

        selectedCell = null;
        updateAll();
    }

    /**
     * Сохраняет партию в выбранный JSON-файл.
     */
    private void saveGame() {
        if (window() == null) {
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить игру");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON files", "*.json"));

        File file = fileChooser.showSaveDialog(window());
        if (file == null) {
            return;
        }

        try {
            saveLoadService.save(engine.getState(), file);
            log("Игра сохранена: " + file.getName());
        } catch (IOException ex) {
            LOG.error("Ошибка сохранения игры", ex);
            Dialogs.showError(window(), ex.getMessage());
        }
    }

    /**
     * Загружает партию из выбранного JSON-файла.
     */
    private void loadGame() {
        if (window() == null) {
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Загрузить игру");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON files", "*.json"));

        File file = fileChooser.showOpenDialog(window());
        if (file == null) {
            return;
        }

        try {
            GameState loaded = saveLoadService.load(file);
            engine.setState(loaded);

            selectedCell = null;
            endDialogShown = false;

            rebuildMap();
            topBar.syncDifficulty(loaded.difficulty);
            updateAll();

            log("Игра загружена: " + file.getName());
        } catch (IOException ex) {
            LOG.error("Ошибка загрузки игры", ex);
            Dialogs.showError(window(), ex.getMessage());
        }
    }

    /**
     * Пишет строку в журнал с номером текущего дня.
     *
     * @param message текст события
     */
    private void log(String message) {
        int day = engine.getState() == null ? 0 : engine.getState().day;
        sidePanel.log("День " + day + ": " + message);
    }

    /**
     * Окно приложения для диалогов.
     *
     * @return окно сцены или null до показа
     */
    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }
}
