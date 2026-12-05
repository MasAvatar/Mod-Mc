package com.animepowers.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Giant clock + expanding bubble shown while time is stopped. */
public class TimeClockEntity extends PowerEntity {
    private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(TimeClockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(TimeClockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(TimeClockEntity.class, EntityDataSerializers.FLOAT);

    public TimeClockEntity(EntityType<? extends TimeClockEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STYLE, 0);
        entityData.define(DURATION, 120);
        entityData.define(RADIUS, 48f);
    }

    public void setup(int style, int duration, float radius) {
        entityData.set(STYLE, style);
        entityData.set(DURATION, duration);
        entityData.set(RADIUS, radius);
    }

    public int getStyle() { return entityData.get(STYLE); }
    public int getDuration() { return entityData.get(DURATION); }
    public float getRadius() { return entityData.get(RADIUS); }

    @Override
    public void tick() {
        super.tick();
        int dur = getDuration();
        if (level().isClientSide) {
            if (tickCount < 16) {
                float r = getRadius() * easeOut(tickCount / 14f);
                for (int i = 0; i < 24; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    level().addParticle(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r,
                            0, 0.05, 0);
                }
            }
            return;
        }
        if (tickCount % 20 == 0 && tickCount < dur) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 4.0f,
                    getStyle() == 0 ? 0.5f : 1.4f);
        }
        if (tickCount > dur + 5) discard();
    }
}
