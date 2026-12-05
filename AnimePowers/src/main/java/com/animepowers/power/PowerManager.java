package com.animepowers.power;

import com.animepowers.config.PowersConfig;
import com.animepowers.entity.AtomicBlastEntity;
import com.animepowers.entity.HollowPurpleEntity;
import com.animepowers.entity.KamehamehaEntity;
import com.animepowers.entity.KnifeEntity;
import com.animepowers.entity.ShadowSoldierEntity;
import com.animepowers.entity.ShockwaveEntity;
import com.animepowers.entity.TimeClockEntity;
import com.animepowers.network.Net;
import com.animepowers.network.Packets;
import com.animepowers.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Cooldowns + the actual activation of each power (server side). */
public final class PowerManager {
    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> LOCKED = new HashMap<>();

    private PowerManager() {}

    public static void resetCooldowns(ServerPlayer p) {
        COOLDOWNS.remove(p.getUUID());
        LOCKED.remove(p.getUUID());
    }

    public static void clearAll() {
        COOLDOWNS.clear();
        LOCKED.clear();
    }

    public static void tryUse(ServerPlayer p, int index) {
        PowerType[] all = PowerType.values();
        if (index < 0 || index >= all.length) return;
        PowerType type = all[index];
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();

        long[] cds = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new long[all.length]);
        if (now < cds[index]) {
            long secs = (cds[index] - now + 19) / 20;
            p.displayClientMessage(Component.translatable("msg.animepowers.cooldown", type.displayName(), secs)
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        Long lock = LOCKED.get(p.getUUID());
        if (lock != null && now < lock) {
            p.displayClientMessage(Component.translatable("msg.animepowers.busy").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!activate(p, level, type)) return;

        int cd = p.isCreative() ? 0 : (int) (type.cooldown * PowersConfig.COOLDOWN_MULTIPLIER.get());
        cds[index] = now + cd;
        if (type.lockTicks > 0) LOCKED.put(p.getUUID(), now + type.lockTicks);
        Net.sendTo(p, new Packets.S2CCooldown(index, cd));
    }

    public static boolean activate(ServerPlayer p, ServerLevel level, PowerType type) {
        return switch (type) {
            case THE_WORLD -> timeStop(p, level, false);
            case SAKUYA -> timeStop(p, level, true);
            case ATOMIC -> atomic(p, level);
            case HOLLOW_PURPLE -> hollowPurple(p, level);
            case SERIOUS_PUNCH -> seriousPunch(p, level);
            case KAMEHAMEHA -> kamehameha(p, level);
            case SHADOW_ARMY -> shadowArmy(p, level);
            case INSTANT_TRANSMISSION -> instantTransmission(p, level);
        };
    }

    // ------------------------------------------------------------------ time stop

    private static boolean timeStop(ServerPlayer p, ServerLevel level, boolean sakuya) {
        int ticks = (PowersConfig.TIME_STOP_SECONDS.get() + (sakuya ? 2 : 0)) * 20;
        double radius = PowersConfig.TIME_STOP_RADIUS.get();
        Vec3 c = p.position();

        TimeStopManager.start(level, p, c, radius, ticks, sakuya);

        TimeClockEntity clock = new TimeClockEntity(ModEntities.TIME_CLOCK.get(), level);
        clock.moveTo(c.x, c.y, c.z);
        PowerUtil.aim(clock, p.getLookAngle().multiply(1, 0, 1));
        clock.setOwner(p);
        clock.setup(sakuya ? 1 : 0, ticks, (float) radius);
        level.addFreshEntity(clock);

        PowerUtil.pose(p, 1, 28);
        if (!sakuya) {
            PowerUtil.sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 4.0f, 0.6f);
            PowerUtil.sound(level, c, SoundEvents.BEACON_ACTIVATE, 4.0f, 0.5f);
            PowerUtil.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0f, 0.5f);
            PowerUtil.title(level, c, radius,
                    Component.literal("THE WORLD!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal("Toki yo tomare!").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC), 0, 35, 12);
            PowerUtil.flash(level, c, radius + 32, 0xD0FFF2B0, 14);
        } else {
            PowerUtil.sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 4.0f, 0.5f);
            PowerUtil.sound(level, c, SoundEvents.BELL_BLOCK, 4.0f, 0.5f);
            PowerUtil.sound(level, c, SoundEvents.ENCHANTMENT_TABLE_USE, 4.0f, 0.5f);
            PowerUtil.title(level, c, radius,
                    Component.literal("PRIVATE SQUARE").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    Component.literal("The maid's time begins...").withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC), 0, 35, 12);
            PowerUtil.flash(level, c, radius + 32, 0xC0B0E0FF, 14);
            spawnKnives(p, level, ticks);
        }
        PowerUtil.shake(level, c, radius, 0.6f, 14);
        return true;
    }

    private static void spawnKnives(ServerPlayer p, ServerLevel level, int zoneTicks) {
        List<LivingEntity> targets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(28),
                e -> e != p && e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof ShadowSoldierEntity)
                        && !(e instanceof TamableAnimal ta && ta.isOwnedBy(p))));
        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        int idx = 0;
        int maxTargets = Math.min(8, targets.size());
        for (int t = 0; t < maxTargets; t++) {
            LivingEntity target = targets.get(t);
            Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
            int per = 12;
            for (int i = 0; i < per; i++) {
                double y = 1 - 2 * (i + 0.5) / per;
                double rr = Math.sqrt(1 - y * y);
                double phi = i * 2.399963;
                Vec3 off = new Vec3(Math.cos(phi) * rr, y, Math.sin(phi) * rr).scale(3.0 + level.random.nextDouble() * 1.2);
                spawnKnife(p, level, center.add(off), center.subtract(center.add(off)), zoneTicks + (idx++ % 8));
            }
        }
        if (targets.isEmpty()) {
            Vec3 look = p.getLookAngle();
            Vec3 right = new Vec3(-look.z, 0, look.x);
            right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
            Vec3 base = p.getEyePosition().add(look.scale(3.5));
            for (int row = 0; row < 3; row++) {
                for (int col = -5; col <= 5; col++) {
                    Vec3 pos = base.add(right.scale(col * 0.8)).add(0, row * 0.8 - 0.6, 0);
                    spawnKnife(p, level, pos, look, zoneTicks + (idx++ % 8));
                }
            }
        }
    }

    private static void spawnKnife(ServerPlayer p, ServerLevel level, Vec3 pos, Vec3 aim, int delay) {
        KnifeEntity k = new KnifeEntity(ModEntities.KNIFE.get(), level);
        k.setOwner(p);
        k.moveTo(pos.x, pos.y, pos.z);
        k.setup(aim, delay);
        level.addFreshEntity(k);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 2, 0.05, 0.05, 0.05, 0.01);
    }

    // ------------------------------------------------------------------ others

    private static boolean atomic(ServerPlayer p, ServerLevel level) {
        AtomicBlastEntity e = new AtomicBlastEntity(ModEntities.ATOMIC.get(), level);
        e.moveTo(p.getX(), p.getY(), p.getZ());
        e.setOwner(p);
        e.setRadius(PowersConfig.ATOMIC_RADIUS.get());
        level.addFreshEntity(e);
        PowerUtil.pose(p, 1, AtomicBlastEntity.CHARGE + 30);
        return true;
    }

    private static boolean hollowPurple(ServerPlayer p, ServerLevel level) {
        HollowPurpleEntity e = new HollowPurpleEntity(ModEntities.HOLLOW_PURPLE.get(), level);
        Vec3 look = p.getLookAngle();
        Vec3 pos = p.getEyePosition().add(look.scale(3.0));
        e.moveTo(pos.x, pos.y, pos.z);
        PowerUtil.aim(e, look);
        e.setOwner(p);
        level.addFreshEntity(e);
        PowerUtil.pose(p, 2, HollowPurpleEntity.CHARGE + 16);
        return true;
    }

    private static boolean seriousPunch(ServerPlayer p, ServerLevel level) {
        ShockwaveEntity e = new ShockwaveEntity(ModEntities.SHOCKWAVE.get(), level);
        Vec3 look = p.getLookAngle();
        Vec3 pos = p.getEyePosition().add(look.scale(0.8));
        e.moveTo(pos.x, pos.y, pos.z);
        PowerUtil.aim(e, look);
        e.setOwner(p);
        level.addFreshEntity(e);
        PowerUtil.pose(p, 1, ShockwaveEntity.WINDUP + 14);
        return true;
    }

    private static boolean kamehameha(ServerPlayer p, ServerLevel level) {
        KamehamehaEntity e = new KamehamehaEntity(ModEntities.KAMEHAMEHA.get(), level);
        Vec3 look = p.getLookAngle();
        Vec3 pos = p.getEyePosition().add(look.scale(1.3)).add(0, -0.25, 0);
        e.moveTo(pos.x, pos.y, pos.z);
        PowerUtil.aim(e, look);
        e.setOwner(p);
        level.addFreshEntity(e);
        PowerUtil.pose(p, 2, KamehamehaEntity.CHARGE + KamehamehaEntity.FIRE + 6);
        return true;
    }

    private static boolean shadowArmy(ServerPlayer p, ServerLevel level) {
        int count = 6;
        Vec3 c = p.position();
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            double x = c.x + Math.cos(a) * 2.6;
            double z = c.z + Math.sin(a) * 2.6;
            ShadowSoldierEntity s = new ShadowSoldierEntity(ModEntities.SHADOW_SOLDIER.get(), level);
            s.moveTo(x, c.y, z, (float) Math.toDegrees(a) + 90f, 0f);
            s.setOwner(p);
            level.addFreshEntity(s);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, c.y + 1.0, z, 40, 0.3, 1.0, 0.3, 0.06);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, c.y + 0.2, z, 25, 0.4, 0.2, 0.4, 0.04);
        }
        PowerUtil.sound(level, c, SoundEvents.WITHER_SPAWN, 1.5f, 0.5f);
        PowerUtil.sound(level, c, SoundEvents.SOUL_ESCAPE, 3.0f, 0.5f);
        PowerUtil.title(level, c, 32, Component.literal("ARISE.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
                Component.literal("Shadow Army").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), 3, 30, 15);
        PowerUtil.flash(level, c, 32, 0x60301060, 14);
        PowerUtil.shake(level, c, 32, 0.4f, 20);
        return true;
    }

    private static boolean instantTransmission(ServerPlayer p, ServerLevel level) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(48));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 target = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(look.scale(0.7));
        Vec3 feet = target.subtract(0, p.getEyeHeight(), 0);
        Vec3 dest = null;
        for (int dy = 0; dy <= 4 && dest == null; dy++) {
            Vec3 cand = feet.add(0, dy, 0);
            AABB box = p.getBoundingBox().move(cand.subtract(p.position()));
            if (level.noCollision(p, box)) dest = cand;
        }
        if (dest == null) {
            p.displayClientMessage(Component.literal("No space to teleport!").withStyle(ChatFormatting.RED), true);
            return false;
        }
        Vec3 from = p.position();
        double dist = from.distanceTo(dest);
        int steps = (int) Math.max(6, dist * 2.5);
        for (int i = 0; i <= steps; i++) {
            Vec3 pt = from.add(dest.subtract(from).scale(i / (double) steps)).add(0, 1.0, 0);
            level.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.08, 0.5, 0.08, 0.0);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 2, 0.2, 0.6, 0.2, 0.2);
        }
        level.sendParticles(ParticleTypes.FLASH, from.x, from.y + 1, from.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, from.x, from.y + 1, from.z, 30, 0.3, 0.8, 0.3, 0.08);
        PowerUtil.sound(level, from, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 1.6f);
        p.connection.teleport(dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        level.sendParticles(ParticleTypes.FLASH, dest.x, dest.y + 1, dest.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, dest.x, dest.y + 1, dest.z, 30, 0.3, 0.8, 0.3, 0.08);
        PowerUtil.sound(level, dest, SoundEvents.ENDERMAN_TELEPORT, 1.5f, 1.2f);
        PowerUtil.sound(level, dest, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8f, 2.0f);
        PowerUtil.flash(level, dest, 24, 0x5070FFC0, 5);
        PowerUtil.shake(level, dest, 24, 0.25f, 6);
        return true;
    }
}
