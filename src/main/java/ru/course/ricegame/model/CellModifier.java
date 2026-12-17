package ru.course.ricegame.model;

/**
 * Каталог строений-модификаторов клетки: символ, название, эффект и имя иконки в ресурсах.
 */
public enum CellModifier {

    OLD_WELL("К", "Старый колодец",
            "Сам поливает клетку, на которой стоит: полив никогда не заканчивается.",
            "old_well"),

    ABANDONED_AQUEDUCT("А", "Заброшенный акведук",
            "В конце дня поливает одну случайную вашу клетку.",
            "abandoned_aqueduct"),

    MAGE_TOWER("М", "Башня мага",
            "Раз в 3 дня даёт дополнительный ход: действие без завершения дня.",
            "mage_tower"),

    FERTILE_VALLEY("Д", "Плодородная долина",
            "Плодородность клетки удваивается при росте риса.",
            "fertile_valley"),

    GOLD_VEIN("З", "Золотая жила",
            "При освоении сразу даёт +15 риса.",
            "gold_vein"),

    UNDERGROUND_SPRING("И", "Подземный источник",
            "При освоении +10 воды, и ещё +1 воды в конце каждого дня.",
            "underground_spring"),

    ANCIENT_RUINS("Р", "Древние руины",
            "При освоении сразу даёт +2 крестьян.",
            "ancient_ruins"),

    WATCHTOWER("С", "Сторожевая башня",
            "Врагу нужно на 2 крестьянина больше, чтобы захватить эту клетку.",
            "watchtower"),

    TRADING_POST("Т", "Торговый пост",
            "Приносит +2 риса в конце каждого дня.",
            "trading_post"),

    SACRED_GROVE("Г", "Священная роща",
            "Увеличивает вместимость крестьян на 3.",
            "sacred_grove"),

    GRANARY("Ам", "Амбар",
            "Хранилище излишков: +3 риса в конце каждого дня.",
            "granary"),

    MILL("Мл", "Мельница",
            "Мельница у воды: +1 воды в конце каждого дня.",
            "mill"),

    MARKET("Ры", "Рынок",
            "Торговля: +1 воды и +2 риса в конце каждого дня.",
            "market"),

    TEMPLE("Хр", "Храм",
            "Притягивает людей: +4 к лимиту крестьян.",
            "temple"),

    BARRACKS("Кз", "Казарма",
            "Готовит ополчение: +1 крестьянин в день бесплатно.",
            "barracks"),

    WAREHOUSE("Ск", "Склад",
            "Запасы воды: +3 воды в конце каждого дня.",
            "warehouse");

    public final String symbol;
    public final String displayName;
    public final String description;
    public final String image;

    /**
     * Создаёт модификатор клетки.
     *
     * @param symbol      буквенное обозначение (историческое, в UI заменено иконкой)
     * @param displayName название строения
     * @param description описание эффекта
     * @param image       имя файла иконки в /images без расширения
     */
    CellModifier(String symbol, String displayName, String description, String image) {
        this.symbol = symbol;
        this.displayName = displayName;
        this.description = description;
        this.image = image;
    }
}
