package com.qualityofcraft;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/** Every number in the modules' settings: its usual limits, and how the menu steps and shows it. */
enum Setting {
    FREECAM_SPEED("Speed", 1, 50, 1, true, "", "", () -> Config.speed, v -> Config.speed = (int) v),
    FREECAM_SPRINT("Sprint speed", 5, 100, 5, true, "", "", () -> Config.fastSpeed, v -> Config.fastSpeed = (int) v),
    SPEED("Speed", 1, 30, 0.5, false, "", "", () -> Config.moveSpeed, v -> Config.moveSpeed = v),
    ADDED_SPEED("Added speed", 0, 30, 0.5, false, "+", "", () -> Config.addedSpeed, v -> Config.addedSpeed = v),
    FLY_SPEED("Fly speed", 1, 10, 1, true, "", "x", () -> Config.flySpeed, v -> Config.flySpeed = (int) v),
    CRIT_CHANCE("Crit chance", 0, 100, 5, true, "", "%", () -> Config.critChance, v -> Config.critChance = (int) v),
    MINE_SPEED("Mine speed", 1, 20, 1, true, "", "x", () -> Config.mineSpeed, v -> Config.mineSpeed = (int) v),
    XRAY_TRANSPARENCY("Block transparency", 0, 100, 10, true, "", "%",
            () -> Config.xrayTransparency, v -> Config.xrayTransparency = (int) v),
    ENTITY_REACH("Entity reach", 0, 10, 0.5, false, "+", "", () -> Config.entityReach, v -> Config.entityReach = v),
    BLOCK_REACH("Block reach", 0, 10, 0.5, false, "+", "", () -> Config.blockReach, v -> Config.blockReach = v),
    HITBOX_SCALE("Size", 1, 10, 0.25, false, "", "x", () -> Config.hitboxScale, v -> Config.hitboxScale = v),
    AIM_STRENGTH("Strength", 1, 20, 1, false, "", "", () -> Config.aimStrength, v -> Config.aimStrength = v),
    AIM_RANGE("Range (blocks)", 1, 64, 1, false, "", "", () -> Config.aimRange, v -> Config.aimRange = v),
    AIM_ANGLE("Angle (degrees)", 5, 180, 5, true, "", "", () -> Config.aimAngle, v -> Config.aimAngle = (int) v),
    LIST_SIZE("Size", 30, 200, 5, true, "", "%", () -> Config.listSize, v -> Config.listSize = (int) v),
    LIST_TRANSPARENCY("Transparency", 0, 90, 10, true, "", "%", () -> Config.listTransparency, v -> Config.listTransparency = (int) v),
    LIST_BACKGROUND("Background transparency", 0, 100, 10, true, "", "%",
            () -> Config.listBackground, v -> Config.listBackground = (int) v),
    AURA_TARGETS("Targets", 1, 5, 1, true, "", "", () -> Config.auraTargets, v -> Config.auraTargets = (int) v),
    TOTEM_DELAY("Delay (ticks)", 0, 20, 1, true, "", "", () -> Config.totemDelay, v -> Config.totemDelay = (int) v),
    TOTEM_HEALTH("Health", 0, 36, 1, true, "", "", () -> Config.totemHealth, v -> Config.totemHealth = (int) v),
    LONG_JUMP("Distance", 1, 50, 1, false, "", "x", () -> Config.longJump, v -> Config.longJump = v),
    JUMP_POWER("Height", 1, 100, 1, false, "", "x", () -> Config.jumpPower, v -> Config.jumpPower = v);

    // "No limits" stops here: beyond it the game freezes while it searches all those blocks
    private static final double NO_LIMIT = 1000;

    final String label;
    final double step;
    private final double min, max;
    private final boolean whole; // whole numbers only
    private final String prefix, suffix;
    private final DoubleSupplier getter;
    private final DoubleConsumer setter;

    Setting(String label, double min, double max, double step, boolean whole, String prefix, String suffix,
            DoubleSupplier getter, DoubleConsumer setter) {
        this.label = label;
        this.min = min;
        this.max = max;
        this.step = step;
        this.whole = whole;
        this.prefix = prefix;
        this.suffix = suffix;
        this.getter = getter;
        this.setter = setter;
    }

    double get() {
        return getter.getAsDouble();
    }

    /** Percentages can't go past 100, limits or not. */
    private double max() {
        return Config.noLimits && !suffix.equals("%") ? NO_LIMIT : max;
    }

    void set(double value) {
        value = whole ? Math.round(value) : Math.round(value * 100) / 100.0;
        setter.accept(Math.max(min, Math.min(max(), value)));
    }

    String shown() {
        double value = get();
        return prefix + (value == Math.rint(value) ? Integer.toString((int) value) : Double.toString(value)) + suffix;
    }

    /** Puts everything back inside its limits. */
    static void limitAll() {
        for (Setting setting : values()) setting.set(setting.get());
    }
}
