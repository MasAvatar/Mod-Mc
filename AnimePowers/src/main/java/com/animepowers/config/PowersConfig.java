package com.animepowers.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class PowersConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue DESTROY_TERRAIN;
    public static final ForgeConfigSpec.IntValue ATOMIC_RADIUS;
    public static final ForgeConfigSpec.DoubleValue ATOMIC_DAMAGE;
    public static final ForgeConfigSpec.IntValue TIME_STOP_SECONDS;
    public static final ForgeConfigSpec.IntValue TIME_STOP_RADIUS;
    public static final ForgeConfigSpec.DoubleValue COOLDOWN_MULTIPLIER;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("general");
        DESTROY_TERRAIN = b.comment("Atomic / Hollow Purple / Kamehameha / Serious Punch destroy blocks. Set false for a harmless show.")
                .define("destroyTerrain", true);
        COOLDOWN_MULTIPLIER = b.comment("Multiplier for all cooldowns (0 = no cooldown). Creative players never have cooldowns.")
                .defineInRange("cooldownMultiplier", 1.0, 0.0, 10.0);
        b.pop();
        b.push("time_stop");
        TIME_STOP_SECONDS = b.comment("How many seconds The World stops time (Sakuya gets +2).")
                .defineInRange("seconds", 6, 2, 30);
        TIME_STOP_RADIUS = b.comment("Radius of the time stop bubble in blocks.")
                .defineInRange("radius", 48, 8, 128);
        b.pop();
        b.push("atomic");
        ATOMIC_RADIUS = b.comment("Blast radius of I AM ATOMIC in blocks.")
                .defineInRange("radius", 22, 6, 60);
        ATOMIC_DAMAGE = b.comment("Damage dealt by the atomic blast.")
                .defineInRange("damage", 120.0, 1.0, 10000.0);
        b.pop();
        SPEC = b.build();
    }

    private PowersConfig() {}
}
