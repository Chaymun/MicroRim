package ru.course.ricegame.ui;

import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.ActionType;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.service.EconomyService;
import ru.course.ricegame.service.GameEngine;

import java.util.function.Consumer;

/**
 * Контекстное меню действий по клетке (ПКМ): набор воды, полив, дом, укрепление, освоение, пропуск.
 */
public class CellActionMenu {

    private final GameEngine engine;
    private final Consumer<MapCell> onSelect;
    private final Consumer<ActionType> onAction;

    /**
     * Создаёт меню действий.
     *
     * @param engine   игровой движок (цены и сложность)
     * @param onSelect выделение клетки перед открытием меню
     * @param onAction выполнение выбранного действия
     */
    public CellActionMenu(GameEngine engine, Consumer<MapCell> onSelect, Consumer<ActionType> onAction) {
        this.engine = engine;
        this.onSelect = onSelect;
        this.onAction = onAction;
    }

    /**
     * Открывает меню действий по клетке в точке курсора.
     *
     * @param anchor  кнопка клетки
     * @param cell    клетка
     * @param screenX координата X экрана
     * @param screenY координата Y экрана
     */
    public void show(Button anchor, MapCell cell, double screenX, double screenY) {
        onSelect.accept(cell);

        ContextMenu menu = new ContextMenu();
        menu.getItems().addAll(
                gatherItem(),
                waterItem(cell),
                houseItem(cell),
                fortItem(cell),
                expandItem(cell),
                item("Пропустить ход",
                        "Ничего не делает и завершает день.\n" +
                                "В конце дня: дома производят крестьян,\n" +
                                "крестьяне собирают рис, рис растёт.",
                        () -> onAction.accept(ActionType.SKIP))
        );

        menu.show(anchor, screenX, screenY);
    }

    /**
     * Пункт набора воды по норме сложности.
     *
     * @return пункт меню
     */
    private CustomMenuItem gatherItem() {
        int amount = engine.getState().difficulty.gatherWaterAmount;

        return item(
                "Набрать воды (+" + amount + ")",
                "Добавляет " + amount + " воды.\nВода нужна для полива риса и постройки домов.",
                () -> onAction.accept(ActionType.GATHER_WATER)
        );
    }

    /**
     * Пункт полива своей клетки без дома.
     *
     * @param cell клетка
     * @return пункт меню
     */
    private CustomMenuItem waterItem(MapCell cell) {
        CustomMenuItem menuItem = item(
                "Полить эту клетку (−" + GameConfig.WATER_RICE_COST + " воды)",
                "Тратит " + GameConfig.WATER_RICE_COST + " воды.\n" +
                        "Поливает именно эту клетку на " + engine.getState().difficulty.wateringDays + " дня.\n" +
                        "Рис растёт только на ПОЛЯХ — клетках без дома:\n" +
                        "+" + GameConfig.GROWTH_PER_FERTILITY + " риса в день за единицу плодородности.\n" +
                        "На клетке с домом рис не растёт.\n" +
                        "Повторный полив обновляет срок действия.",
                () -> onAction.accept(ActionType.WATER_RICE)
        );

        menuItem.setDisable(cell.owner != Owner.PLAYER || cell.house);
        return menuItem;
    }

    /**
     * Пункт постройки дома на своей клетке.
     *
     * @param cell клетка
     * @return пункт меню
     */
    private CustomMenuItem houseItem(MapCell cell) {
        CustomMenuItem menuItem = item(
                "Построить дом здесь (−" + GameConfig.BUILD_HOUSE_RICE_COST + " риса, −" +
                        GameConfig.BUILD_HOUSE_WATER_COST + " воды, −" +
                        GameConfig.BUILD_HOUSE_PEASANT_COST + " крестьянин)",
                "Тратит " + GameConfig.BUILD_HOUSE_RICE_COST + " риса, " +
                        GameConfig.BUILD_HOUSE_WATER_COST + " воды и " +
                        GameConfig.BUILD_HOUSE_PEASANT_COST + " крестьянина.\n" +
                        "Дом строится на этой клетке: она станет поселением\n" +
                        "и перестанет быть полем (рис на ней больше не растёт).\n" +
                        "Дом производит " + GameConfig.HOUSE_PEASANT_PRODUCTION +
                        " крестьянина в день (стоимость: " + GameConfig.NEW_PEASANT_RICE_COST +
                        " риса) и даёт +" + GameConfig.PEASANTS_PER_HOUSE_CAPACITY + " к лимиту крестьян.",
                () -> onAction.accept(ActionType.BUILD_HOUSE)
        );

        menuItem.setDisable(cell.owner != Owner.PLAYER || cell.house);
        return menuItem;
    }

    /**
     * Пункт укрепления своей клетки до следующего уровня.
     *
     * @param cell клетка
     * @return пункт меню
     */
    private CustomMenuItem fortItem(MapCell cell) {
        int nextLevel = cell.fortLevel + 1;
        int riceCost = EconomyService.fortRiceCost(cell);
        int waterCost = EconomyService.fortWaterCost(cell);

        String text = cell.fortLevel >= GameConfig.FORT_MAX_LEVEL
                ? "Укрепление максимального уровня (" + GameConfig.FORT_MAX_LEVEL + ")"
                : "Укрепить клетку до уровня " + nextLevel +
                        " (−" + riceCost + " риса, −" + waterCost + " воды)";

        CustomMenuItem menuItem = item(
                text,
                "Строит укрепление на вашей клетке: уровень " + nextLevel +
                        " из " + GameConfig.FORT_MAX_LEVEL + ".\n" +
                        "Стоимость растёт с уровнем: " + GameConfig.FORT_RICE_COST +
                        " риса и " + GameConfig.FORT_WATER_COST + " воды за уровень.\n" +
                        "Каждый уровень добавляет врагу +" + GameConfig.FORT_DEFENSE_BONUS +
                        " крестьян для захвата этой клетки.\n" +
                        "При потере клетки укрепление разрушается.",
                () -> onAction.accept(ActionType.BUILD_FORT)
        );

        menuItem.setDisable(cell.owner != Owner.PLAYER || cell.fortLevel >= GameConfig.FORT_MAX_LEVEL);
        return menuItem;
    }

    /**
     * Пункт освоения клетки с расчётом цены и подсказкой о защите.
     *
     * @param cell клетка
     * @return пункт меню
     */
    private CustomMenuItem expandItem(MapCell cell) {
        int required = EconomyService.captureRequiredPeasants(cell, Owner.PLAYER);
        boolean adjacent = engine.getState().map.isAdjacentToOwned(cell, Owner.PLAYER);
        int riceCost = EconomyService.captureRiceCost(required);

        String text = "Освоить территорию [" + cell.row + ":" + cell.col +
                "] (нужно " + required + " крестьян, " + riceCost + " риса)";

        StringBuilder tip = new StringBuilder();
        tip.append("Захватывает клетку и тратит ").append(required).append(" крестьян и ")
                .append(riceCost).append(" риса.\n");
        tip.append("При неудаче теряется 1 крестьянин.\n");
        tip.append("Каждое освоение навсегда −").append(GameConfig.EXPANSION_CAPACITY_PENALTY)
                .append(" к лимиту крестьян.\n");
        tip.append("Плодородность клетки: ").append(cell.fertility).append(".\n");

        if (cell.owner == Owner.AI) {
            tip.append("Клетка противника: цена захвата ×")
                    .append(GameConfig.ENEMY_CAPTURE_MULTIPLIER)
                    .append(" (крестьяне и рис).\n");
        }

        if (cell.fortLevel > 0 && cell.owner != Owner.PLAYER) {
            tip.append("Укрепление уровня ").append(cell.fortLevel)
                    .append(": врагу +").append(GameConfig.FORT_DEFENSE_BONUS * cell.fortLevel)
                    .append(" крестьян.\n");
        }

        if (cell.modifier == CellModifier.WATCHTOWER) {
            tip.append("Сторожевая башня: +").append(GameConfig.WATCHTOWER_DEFENSE_BONUS)
                    .append(" к защите.\n");
        }

        if (cell.owner == Owner.PLAYER) {
            tip.append("Клетка уже принадлежит вам.");
        } else if (!adjacent) {
            tip.append("Сейчас недоступна: нет общей границы с вашей территорией.");
        } else {
            tip.append("Осваивать можно только клетки рядом со своей территорией.");
        }

        CustomMenuItem menuItem = item(text, tip.toString(), () -> onAction.accept(ActionType.EXPAND));
        menuItem.setDisable(
                cell.owner == Owner.PLAYER || !adjacent ||
                engine.getState().player.rice < riceCost
        );

        return menuItem;
    }

    /**
     * Пункт меню с текстом, подсказкой и действием.
     *
     * @param text    текст пункта
     * @param tooltip подсказка
     * @param action  выполняемое действие
     * @return пункт меню
     */
    private CustomMenuItem item(String text, String tooltip, Runnable action) {
        Label label = new Label(text);
        Tooltip.install(label, new Tooltip(tooltip));

        CustomMenuItem menuItem = new CustomMenuItem(label);
        menuItem.setOnAction(e -> action.run());

        return menuItem;
    }
}
