package ru.course.ricegame.model;

/**
 * Уровень сложности: параметры сбора воды, полива, стартовых бонусов и агрессии компьютера.
 */
public enum Difficulty {

    EASY("Лёгкий", 6, 3, 0, 0, 0, false),
    NORMAL("Средний", 4, 3, 0, 0, 0, false),
    HARD("Сложный", 4, 2, 20, 40, 2, true);

    public final String displayName;
    public final int gatherWaterAmount;
    public final int wateringDays;
    public final int aiBonusWater;
    public final int aiBonusRice;
    public final int aiBonusPeasants;
    public final boolean aggressiveAi;

    /**
     * Создаёт уровень сложности с набором параметров.
     *
     * @param displayName       название для интерфейса
     * @param gatherWaterAmount сколько воды даёт сбор
     * @param wateringDays      длительность полива в днях
     * @param aiBonusWater      бонус воды компьютеру на старте
     * @param aiBonusRice       бонус риса компьютеру на старте
     * @param aiBonusPeasants   бонус крестьян компьютеру на старте
     * @param aggressiveAi      атакует ли компьютер при первой возможности
     */
    Difficulty(
            String displayName,
            int gatherWaterAmount,
            int wateringDays,
            int aiBonusWater,
            int aiBonusRice,
            int aiBonusPeasants,
            boolean aggressiveAi
    ) {
        this.displayName = displayName;
        this.gatherWaterAmount = gatherWaterAmount;
        this.wateringDays = wateringDays;
        this.aiBonusWater = aiBonusWater;
        this.aiBonusRice = aiBonusRice;
        this.aiBonusPeasants = aiBonusPeasants;
        this.aggressiveAi = aggressiveAi;
    }

    /**
     * Краткое описание эффектов уровня для окна правил и подтверждения смены.
     *
     * @return многострочный текст эффектов
     */
    public String effectsText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Сбор воды: +").append(gatherWaterAmount).append(".\n");
        sb.append("Полив поля: ").append(wateringDays).append(" дн.\n");

        if (aiBonusWater > 0 || aiBonusRice > 0 || aiBonusPeasants > 0) {
            sb.append("Старт компьютера: +").append(aiBonusWater).append(" воды, +")
                    .append(aiBonusRice).append(" риса, +").append(aiBonusPeasants)
                    .append(" крестьян.\n");
        }

        sb.append(aggressiveAi
                ? "Компьютер действует агрессивно: атакует при первой возможности."
                : "Компьютер действует осторожно.");

        return sb.toString();
    }
}
