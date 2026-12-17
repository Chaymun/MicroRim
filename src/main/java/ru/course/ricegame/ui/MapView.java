package ru.course.ricegame.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Карта поля: сетка клеток-кнопок с индикаторами и иконками построек.
 */
public class MapView {

    /**
     * Обработчик контекстного меню клетки.
     */
    @FunctionalInterface
    public interface CellMenuHandler {

        /**
         * Открывает меню действий по клетке.
         *
         * @param button  кнопка клетки (якорь меню)
         * @param cell    клетка
         * @param screenX координата X экрана
         * @param screenY координата Y экрана
         */
        void open(Button button, MapCell cell, double screenX, double screenY);
    }

    private static final Logger LOG = LogManager.getLogger(MapView.class);

    private final GridPane grid = new GridPane();
    private final ScrollPane scroll = new ScrollPane();
    private final Map<MapCell, CellView> views = new HashMap<>();
    private final Map<CellModifier, Image> icons = new EnumMap<>(CellModifier.class);
    private final Image houseImage = loadIcon("/images/house.png");

    /**
     * Создаёт представление карты с прокруткой.
     */
    public MapView() {
        grid.setHgap(2);
        grid.setVgap(2);
        grid.setPadding(new Insets(8));

        scroll.setContent(grid);
        scroll.setFitToHeight(true);
        scroll.setFitToWidth(true);
    }

    /**
     * Корневой узел карты для размещения в компоновке.
     *
     * @return ScrollPane с сеткой клеток
     */
    public Parent getRoot() {
        return scroll;
    }

    /**
     * Строит сетку клеток новой карты и навешивает обработчики.
     *
     * @param map     игровое поле
     * @param onSelect выбор клетки левой кнопкой
     * @param onMenu   открытие меню действий правой кнопкой
     */
    public void build(GameMap map, Consumer<MapCell> onSelect, CellMenuHandler onMenu) {
        views.clear();
        grid.getChildren().clear();

        for (int r = 0; r < map.rows; r++) {
            for (int c = 0; c < map.cols; c++) {
                MapCell cell = map.getCell(r, c);
                CellView view = createCellView(cell, onSelect, onMenu);

                views.put(cell, view);
                grid.add(view.button, c, r);
            }
        }
    }

    /**
     * Обновляет индикаторы, цвета и подсказки всех клеток по состоянию партии.
     *
     * @param map      игровое поле
     * @param selected выделенная клетка (может быть null)
     */
    public void update(GameMap map, MapCell selected) {
        List<MapCell> targets = map.getAvailableTargets(Owner.PLAYER);

        for (Map.Entry<MapCell, CellView> entry : views.entrySet()) {
            updateCell(entry.getKey(), entry.getValue(), targets, selected);
        }
    }

    /**
     * Создаёт кнопку клетки с угловыми индикаторами и иконками.
     *
     * @param cell     клетка поля
     * @param onSelect обработчик выбора
     * @param onMenu   обработчик контекстного меню
     * @return представление клетки
     */
    private CellView createCellView(MapCell cell, Consumer<MapCell> onSelect, CellMenuHandler onMenu) {
        Label ownerLabel = new Label();
        ownerLabel.getStyleClass().add("cell-owner");
        StackPane.setAlignment(ownerLabel, Pos.TOP_LEFT);

        ImageView modifierView = new ImageView();
        modifierView.setFitWidth(32);
        modifierView.setFitHeight(32);
        modifierView.setVisible(false);
        StackPane.setAlignment(modifierView, Pos.CENTER);

        ImageView houseView = new ImageView(houseImage);
        houseView.setFitWidth(20);
        houseView.setFitHeight(20);
        houseView.setVisible(false);
        StackPane.setAlignment(houseView, Pos.TOP_RIGHT);

        Label fertilityBadge = new Label();
        fertilityBadge.setVisible(false);
        fertilityBadge.getStyleClass().add("cell-fertility");
        StackPane.setAlignment(fertilityBadge, Pos.BOTTOM_RIGHT);

        Label wateringBadge = new Label();
        wateringBadge.setVisible(false);
        wateringBadge.getStyleClass().add("cell-watering");
        StackPane.setAlignment(wateringBadge, Pos.BOTTOM_LEFT);

        StackPane content = new StackPane(
                ownerLabel, modifierView, houseView, fertilityBadge, wateringBadge
        );
        content.setPrefSize(68, 68);

        Button button = new Button();
        button.getStyleClass().add("cell");
        button.setMinSize(72, 72);
        button.setPrefSize(72, 72);
        button.setMaxSize(72, 72);
        button.setGraphic(content);
        button.setTooltip(new Tooltip());

        button.setOnAction(e -> onSelect.accept(cell));
        button.setOnContextMenuRequested(e -> {
            onMenu.open(button, cell, e.getScreenX(), e.getScreenY());
            e.consume();
        });

        return new CellView(button, ownerLabel, modifierView, houseView, fertilityBadge, wateringBadge);
    }

    /**
     * Обновляет одну клетку: цвета владельца, цели, выделения и индикаторы.
     *
     * @param cell     клетка поля
     * @param view     представление клетки
     * @param targets  доступные игроку цели освоения
     * @param selected выделенная клетка
     */
    private void updateCell(MapCell cell, CellView view, List<MapCell> targets, MapCell selected) {
        Button button = view.button;

        button.getStyleClass().removeAll("cell-player", "cell-ai", "cell-target", "cell-selected");

        if (cell.owner == Owner.PLAYER) {
            button.getStyleClass().add("cell-player");
        } else if (cell.owner == Owner.AI) {
            button.getStyleClass().add("cell-ai");
        }

        if (targets.contains(cell)) {
            button.getStyleClass().add("cell-target");
        }

        if (cell.equals(selected)) {
            button.getStyleClass().add("cell-selected");
        }

        updateIndicators(cell, view);
        button.getTooltip().setText(tooltipText(cell));
    }

    /**
     * Расставляет угловые цифры и иконки клетки.
     *
     * @param cell клетка поля
     * @param view представление клетки
     */
    private void updateIndicators(MapCell cell, CellView view) {
        if (cell.owner == Owner.NONE) {
            view.ownerLabel.setText(String.valueOf(cell.requiredPeasants));
            view.houseView.setVisible(false);
            view.fertilityBadge.setVisible(false);
            view.wateringBadge.setVisible(false);
        } else {
            String ownerText = cell.owner == Owner.PLAYER ? "P" : "AI";
            view.ownerLabel.setText(cell.fortLevel > 0 ? ownerText + "+" + cell.fortLevel : ownerText);

            view.houseView.setVisible(cell.house);

            view.fertilityBadge.setText(String.valueOf(cell.fertility));
            view.fertilityBadge.setVisible(true);

            view.wateringBadge.setText(String.valueOf(cell.wateredDays));
            view.wateringBadge.setVisible(true);
        }

        Image icon = cell.modifier == null ? null : modifierImage(cell.modifier);
        view.modifierView.setImage(icon);
        view.modifierView.setVisible(icon != null);
    }

    /**
     * Текст подсказки клетки: координаты, владелец, цены, полив и строение.
     *
     * @param cell клетка поля
     * @return многострочный текст подсказки
     */
    private String tooltipText(MapCell cell) {
        String ownerText = switch (cell.owner) {
            case PLAYER -> "игрок";
            case AI -> "компьютер";
            default -> "никто";
        };

        String detailsLine = cell.owner == Owner.NONE
                ? ""
                : "Тип: " + (cell.house ? "поселение (дом)" : "поле") + "\n" +
                  "Полив клетки: " + cell.wateredDays + " дн.\n";

        String fortLine = cell.fortLevel > 0
                ? "Укрепление: уровень " + cell.fortLevel + " (врагу +" +
                  GameConfig.FORT_DEFENSE_BONUS * cell.fortLevel + " крестьян при захвате)\n"
                : "";

        String modifierLine = cell.modifier == null
                ? ""
                : "Модификатор: " + cell.modifier.displayName + "\n" +
                  cell.modifier.description + "\n";

        return "Клетка [" + cell.row + ":" + cell.col + "]\n" +
                "Владелец: " + ownerText + "\n" +
                "Нужно крестьян для освоения: " + cell.requiredPeasants + "\n" +
                "Плодородность: " + cell.fertility + "\n" +
                detailsLine +
                fortLine +
                modifierLine +
                "ПКМ — меню действий";
    }

    /**
     * Иконка строения из кэша (загружается один раз).
     *
     * @param modifier модификатор клетки
     * @return изображение или null при ошибке загрузки
     */
    private Image modifierImage(CellModifier modifier) {
        if (!icons.containsKey(modifier)) {
            icons.put(modifier, loadIcon("/images/" + modifier.image + ".png"));
        }

        return icons.get(modifier);
    }

    /**
     * Загружает иконку из ресурсов; при ошибке пишет лог и возвращает null.
     *
     * @param path путь ресурса, например /images/house.png
     * @return изображение или null
     */
    private Image loadIcon(String path) {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            if (in == null) {
                LOG.error("Иконка не найдена в ресурсах: {}", path);
                return null;
            }

            return new Image(in);
        } catch (IOException | RuntimeException ex) {
            LOG.error("Не удалось загрузить иконку: {}", path, ex);
            return null;
        }
    }

    /**
     * Набор узлов одной клетки: кнопка, индикаторы и иконки.
     */
    private static final class CellView {
        final Button button;
        final Label ownerLabel;
        final ImageView modifierView;
        final ImageView houseView;
        final Label fertilityBadge;
        final Label wateringBadge;

        /**
         * Создаёт представление клетки.
         *
         * @param button         кнопка клетки
         * @param ownerLabel     владелец/цена освоения
         * @param modifierView   иконка строения
         * @param houseView      иконка дома
         * @param fertilityBadge плодородность
         * @param wateringBadge  дни полива
         */
        CellView(
                Button button,
                Label ownerLabel,
                ImageView modifierView,
                ImageView houseView,
                Label fertilityBadge,
                Label wateringBadge
        ) {
            this.button = button;
            this.ownerLabel = ownerLabel;
            this.modifierView = modifierView;
            this.houseView = houseView;
            this.fertilityBadge = fertilityBadge;
            this.wateringBadge = wateringBadge;
        }
    }
}
