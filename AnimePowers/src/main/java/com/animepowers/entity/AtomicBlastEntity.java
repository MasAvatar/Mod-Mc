package com.animepowers.entity;

import com.animepowers.config.PowersConfig;
import com.animepowers.power.PowerUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** "I AM ATOMIC": violet magic circle charge, then a colossal blast. */
public class AtomicBlastEntity extends PowerEntity {
    public static final int CHARGE = 80;
    public static final int BLAST_LIFE = 160;

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(AtomicBlastEntity.class, EntityDataSerializers.FLOAT);

    private final Set<UUID> hit = new HashSet<>();
    private double carved = 0;

    public AtomicBlastEntity(EntityType<? extends AtomicBlastEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RADIUS, 22f);
    }

    public float getRadius() { return entityData.get(RADIUS); }
    public void setRadius(float r) { entityData.set(RADIUS, r); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientFx();
        } else {
            serverTick((ServerLevel) level());
        }
    }

    private void serverTick(ServerLevel sl) {
        Entity owner = getOwner();
        int t = tickCount;
        Vec3 pos = position();

        if (t <= CHARGE) {
            rootOwner(owner);
            if (t == 1) {
                PowerUtil.sound(sl, pos, SoundEvents.ENDER_DRAGON_GROWL, 4.0f, 0.5f);
                PowerUtil.sound(sl, pos, SoundEvents.BEACON_ACTIVATE, 4.0f, 0.5f);
                PowerUtil.title(sl, pos, 48, Component.literal("I...").withStyle(ChatFormatting.LIGHT_PURPLE), null, 3, 30, 5);
            }
            if (t == 40) {
                PowerUtil.title(sl, pos, 48, Component.literal("AM...").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), null, 2, 30, 5);
            }
            if (t % 10 == 0 && t < CHARGE) {
                PowerUtil.sound(sl, pos, SoundEvents.BEACON_AMBIENT, 3.0f, 0.5f + t / 80f);
                PowerUtil.shake(sl, pos, 64, 0.1f + 0.5f * t / CHARGE, 14);
            }
            if (t == CHARGE) {
                PowerUtil.title(sl, pos, 64, Component.literal("ATOMIC!!!").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
                        null, 0, 40, 20);
                PowerUtil.sound(sl, pos, SoundEvents.GENERIC_EXPLODE, 8.0f, 0.5f);
                PowerUtil.sound(sl, pos, SoundEvents.WARDEN_SONIC_BOOM, 8.0f, 0.5f);
                PowerUtil.sound(sl, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0f, 0.5f);
                PowerUtil.flash(sl, pos, 128, 0xFFFFE0FF, 40);
                PowerUtil.shake(sl, pos, 128, 1.5f, 70);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 2, pos.z, 1, 0, 0, 0, 0);
            }
            return;
        }

        int bt = t - CHARGE;
        float radius = getRadius();
        double rNow = radius * easeOut(Math.min(1f, bt / 22f));

        AABB box = new AABB(pos, pos).inflate(radius + 2);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
            if (hit.contains(e.getUUID())) continue;
            if (PowerUtil.isOwnerAlly(e, ownerUUID)) continue;
            double d = e.position().distanceTo(pos);
            if (d > rNow) continue;
            hit.add(e.getUUID());
            e.hurt(sl.damageSources().explosion(this, owner), PowersConfig.ATOMIC_DAMAGE.get().floatValue());
            Vec3 dir = e.position().subtract(pos).add(0, 0.5, 0).normalize();
            e.setDeltaMovement(dir.scale(2.8).add(0, 0.6, 0));
            e.hurtMarked = true;
        }

        if (PowersConfig.DESTROY_TERRAIN.get() && rNow > carved) {
            PowerUtil.carve(sl, blockPosition(), rNow, carved);
            carved = rNow;
        }
        if (bt % 20 == 0 && bt < 100) {
            PowerUtil.sound(sl, pos, SoundEvents.GENERIC_EXPLODE, 6.0f, 0.4f + level().random.nextFloat() * 0.2f);
        }
        if (bt > BLAST_LIFE) discard();
    }

    private void clientFx() {
        int t = tickCount;
        double x = getX(), y = getY(), z = getZ();
        if (t < CHARGE) {
            float k = t / (float) CHARGE;
            for (int i = 0; i < 3 + (int) (6 * k); i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 4;
                double h = random.nextDouble() * 9;
                level().addParticle(ParticleTypes.DRAGON_BREATH, x + Math.cos(a) * r, y + h, z + Math.sin(a) * r,
                        -Math.cos(a) * 0.25, 0.04, -Math.sin(a) * 0.25);
            }
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, x + (random.nextDouble() - 0.5) * 3, y + random.nextDouble() * 20, z + (random.nextDouble() - 0.5) * 3,
                        0, 0.3, 0);
            }
        } else {
            int bt = t - CHARGE;
            float radius = getRadius();
            if (bt < 24) {
                double r = radius * easeOut(bt / 22f);
                for (int i = 0; i < 30; i++) {
                    Vec3 d = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).normalize();
                    level().addParticle(ParticleTypes.POOF, x + d.x * r, y + d.y * r, z + d.z * r, d.x * 0.8, d.y * 0.8, d.z * 0.8);
                }
            }
            if (bt < 80) {
                double h = radius * 2.4 * easeOut(bt / 45f);
                for (int i = 0; i < 6; i++) {
                    level().addParticle(ParticleTypes.LARGE_SMOKE, x + (random.nextDouble() - 0.5) * radius * 0.5,
                            y + random.nextDouble() * h, z + (random.nextDouble() - 0.5) * radius * 0.5, 0, 0.15, 0);
                }
            }
        }
    }
}
