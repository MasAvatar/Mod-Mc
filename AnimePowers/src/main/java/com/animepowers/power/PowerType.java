package com.animepowers.power;

import net.minecraft.network.chat.Component;

public enum PowerType {
    THE_WORLD("the_world", 0xFFC400, 20 * 30, 0),
    SAKUYA("sakuya", 0x4FA8FF, 20 * 35, 0),
    ATOMIC("atomic", 0xB04CFF, 20 * 60, 20 * 12),
    HOLLOW_PURPLE("hollow_purple", 0xC15BFF, 20 * 40, 20 * 6),
    SERIOUS_PUNCH("serious_punch", 0xFF5A3C, 20 * 25, 20 * 4),
    KAMEHAMEHA("kamehameha", 0x39D0FF, 20 * 30, 20 * 6),
    SHADOW_ARMY("shadow_army", 0x6A3DE8, 20 * 50, 20 * 3),
    INSTANT_TRANSMISSION("instant_transmission", 0x38E8A0, 20 * 4, 0);

    public final String id;
    public final int color;
    public final int cooldown;
    public final int lockTicks;

    PowerType(String id, int color, int cooldown, int lockTicks) {
        this.id = id;
        this.color = color;
        this.cooldown = cooldown;
        this.lockTicks = lockTicks;
    }

    public Component displayName() {
        return Component.translatable("power.animepowers." + id);
    }

    public Component description() {
        return Component.translatable("power.animepowers." + id + ".desc");
    }

    public static PowerType byIndex(int i) {
        PowerType[] v = values();
        return v[Math.floorMod(i, v.length)];
    }

    public static PowerType byId(String id) {
        for (PowerType t : values()) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }
}
