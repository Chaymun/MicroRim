package ru.course.ricegame.service;

import ru.course.ricegame.config.GameConfig;
import ru.course.ricegame.model.CellModifier;
import ru.course.ricegame.model.Difficulty;
import ru.course.ricegame.model.GameMap;
import ru.course.ricegame.model.MapCell;
import ru.course.ricegame.model.Owner;
import ru.course.ricegame.model.Player;

import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Экономика конца дня: производство крестьян, авторост риса на политых полях,
 * бонусы строений и расчёт цен захвата и укреплений.
 */
public class EconomyService {

    private static final Random RANDOM = new Random();

    /**
     * Завершает день стороны на лёгком уровне сложности.
     *
     * @param player сторона
     * @param map    игровое поле
     * @return текст события конца дня (пустой, если событий нет)
     */
    public static String endDay(Player player, GameMap map) {
        return endDay(player, map, Difficulty.EASY);
    }

    /**
     * Завершает день стороны: крестьяне, рост риса, бонусы строений, акведуки.
     *
     * @param player     сторона
     * @param map        игровое поле
     * @param difficulty уровень сложности (длительность полива акведука)
     * @return текст события конца дня (пустой, если событий нет)
     */
    public static String endDay(Player player, GameMap map, Difficulty difficulty) {
        createPeasants(player, map);

        List<MapCell> owned = ownedCells(player, map);

        keepWellsWatered(owned);

        int growth = riceGrowth(owned);
        decrementWatering(owned);

        player.addRice(growth);
        player.ricePool = 0;

        player.addWater(owned.stream().mapToInt(EconomyService::dailyWaterBonus).sum());
        player.addRice(owned.stream().mapToInt(EconomyService::dailyRiceBonus).sum());

        owned.stream()
                .filter(cell -> cell.modifier == CellModifier.ABANDONED_AQUEDUCT)
                .forEach(cell -> waterRandomOwnedCell(player, map, difficulty.wateringDays));

        return "";
    }

    /**
     * Сколько крестьян нужно атакующему для захвата клетки:
     * база ×2 за вражеского владельца, плюс укрепление и сторожевая башня.
     *
     * @param cell     целевая клетка
     * @param attacker атакующая сторона
     * @return требуемое число крестьян
     */
    public static int captureRequiredPeasants(MapCell cell, Owner attacker) {
        int required = cell.requiredPeasants;

        if (cell.owner != Owner.NONE && cell.owner != attacker) {
            required *= GameConfig.ENEMY_CAPTURE_MULTIPLIER;
            required += GameConfig.FORT_DEFENSE_BONUS * cell.fortLevel;
        }

        if (cell.modifier == CellModifier.WATCHTOWER) {
            required += GameConfig.WATCHTOWER_DEFENSE_BONUS;
        }

        return required;
    }

    /**
     * Цена захвата в рисе: требуемые крестьяне, умноженные на коэффициент.
     *
     * @param requiredPeasants требуемое число крестьян
     * @return стоимость в рисе
     */
    public static int captureRiceCost(int requiredPeasants) {
        return requiredPeasants * GameConfig.EXPANSION_RICE_COST;
    }

    /**
     * Цена следующего уровня укрепления в рисе (растёт с уровнем).
     *
     * @param cell укрепляемая клетка
     * @return стоимость в рисе
     */
    public static int fortRiceCost(MapCell cell) {
        return GameConfig.FORT_RICE_COST * (cell.fortLevel + 1);
    }

    /**
     * Цена следующего уровня укрепления в воде (растёт с уровнем).
     *
     * @param cell укрепляемая клетка
     * @return стоимость в воде
     */
    public static int fortWaterCost(MapCell cell) {
        return GameConfig.FORT_WATER_COST * (cell.fortLevel + 1);
    }

    /**
     * Лимит крестьян стороны: дома, рощи и храмы минус постоянный штраф за земли.
     *
     * @param player сторона
     * @param map    игровое поле
     * @return лимит крестьян (не меньше 1)
     */
    public static int capacity(Player player, GameMap map) {
        int cap = player.houses * GameConfig.PEASANTS_PER_HOUSE_CAPACITY
                + map.countModifier(player.type, CellModifier.SACRED_GROVE) * GameConfig.GROVE_CAPACITY_BONUS
                + map.countModifier(player.type, CellModifier.TEMPLE) * GameConfig.TEMPLE_CAPACITY_BONUS
                - player.capacityPenalty;

        return Math.max(1, cap);
    }

    /**
     * Ожидаемый прирост риса за день на политых полях стороны.
     *
     * @param player сторона
     * @param map    игровое поле
     * @return прирост риса в день
     */
    public static int dailyRiceGrowth(Player player, GameMap map) {
        return ownedCells(player, map).stream()
                .filter(cell -> !cell.house && cell.wateredDays > 0)
                .mapToInt(cell -> fertilityOf(cell) * GameConfig.GROWTH_PER_FERTILITY)
                .sum();
    }

    /**
     * Клетки, принадлежащие стороне.
     *
     * @param player сторона
     * @param map    игровое поле
     * @return список своих клеток
     */
    private static List<MapCell> ownedCells(Player player, GameMap map) {
        return map.getAllCells().stream()
                .filter(cell -> cell.owner == player.type)
                .collect(Collectors.toList());
    }

    /**
     * Старый колодец держит свою клетку политой постоянно.
     *
     * @param owned свои клетки стороны
     */
    private static void keepWellsWatered(List<MapCell> owned) {
        owned.stream()
                .filter(cell -> cell.modifier == CellModifier.OLD_WELL && cell.wateredDays <= 0)
                .forEach(cell -> cell.wateredDays = 1);
    }

    /**
     * Авторост риса на политых полях (клетках без дома).
     *
     * @param owned свои клетки стороны
     * @return прирост риса за день
     */
    private static int riceGrowth(List<MapCell> owned) {
        return owned.stream()
                .filter(cell -> cell.wateredDays > 0 && !cell.house)
                .mapToInt(cell -> fertilityOf(cell) * GameConfig.GROWTH_PER_FERTILITY)
                .sum();
    }

    /**
     * Плодородность клетки с учётом удвоения в плодородной долине.
     *
     * @param cell клетка поля
     * @return эффективная плодородность
     */
    private static int fertilityOf(MapCell cell) {
        return cell.modifier == CellModifier.FERTILE_VALLEY
                ? cell.fertility * GameConfig.VALLEY_FERTILITY_MULTIPLIER
                : cell.fertility;
    }

    /**
     * Списывает один день полива со всех политых клеток, кроме вечных колодцев.
     *
     * @param owned свои клетки стороны
     */
    private static void decrementWatering(List<MapCell> owned) {
        owned.stream()
                .filter(cell -> cell.wateredDays > 0 && cell.modifier != CellModifier.OLD_WELL)
                .forEach(cell -> cell.wateredDays--);
    }

    /**
     * Ежедневный бонус воды от строения на клетке.
     *
     * @param cell клетка со строением
     * @return прибавка воды (0 без строения)
     */
    private static int dailyWaterBonus(MapCell cell) {
        if (cell.modifier == null) {
            return 0;
        }

        return switch (cell.modifier) {
            case UNDERGROUND_SPRING -> GameConfig.SPRING_DAILY_WATER;
            case MILL -> GameConfig.MILL_DAILY_WATER;
            case MARKET -> GameConfig.MARKET_DAILY_WATER;
            case WAREHOUSE -> GameConfig.WAREHOUSE_DAILY_WATER;
            default -> 0;
        };
    }

    /**
     * Ежедневный бонус риса от строения на клетке.
     *
     * @param cell клетка со строением
     * @return прибавка риса (0 без строения)
     */
    private static int dailyRiceBonus(MapCell cell) {
        if (cell.modifier == null) {
            return 0;
        }

        return switch (cell.modifier) {
            case TRADING_POST -> GameConfig.TRADING_POST_DAILY_RICE;
            case GRANARY -> GameConfig.GRANARY_DAILY_RICE;
            case MARKET -> GameConfig.MARKET_DAILY_RICE;
            default -> 0;
        };
    }

    /**
     * Дома производят крестьян за рис, казармы — бесплатно, в пределах лимита.
     *
     * @param player сторона
     * @param map    игровое поле
     */
    private static void createPeasants(Player player, GameMap map) {
        int capacity = capacity(player, map);

        int paid = player.houses * GameConfig.HOUSE_PEASANT_PRODUCTION;
        int created = 0;

        while (created < paid && player.peasants < capacity && player.rice >= GameConfig.NEW_PEASANT_RICE_COST) {
            player.peasants++;
            player.rice -= GameConfig.NEW_PEASANT_RICE_COST;
            created++;
        }

        int free = map.countModifier(player.type, CellModifier.BARRACKS) * GameConfig.BARRACKS_DAILY_PEASANT;
        int freeCreated = 0;

        while (freeCreated < free && player.peasants < capacity) {
            player.peasants++;
            freeCreated++;
        }
    }

    /**
     * Акведук поливает одну случайную свою клетку.
     *
     * @param player       сторона
     * @param map          игровое поле
     * @param wateringDays длительность полива в днях
     */
    private static void waterRandomOwnedCell(Player player, GameMap map, int wateringDays) {
        List<MapCell> owned = ownedCells(player, map);

        if (!owned.isEmpty()) {
            owned.get(RANDOM.nextInt(owned.size())).wateredDays = wateringDays;
        }
    }
}
