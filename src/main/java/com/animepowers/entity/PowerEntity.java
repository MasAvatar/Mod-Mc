package com.animepowers.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/** Base class of all "effect" entities (they only exist to run a timeline and be rendered). */
public abstract class PowerEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(PowerEntity.class, EntityDataSerializers.INT);

    @Nullable
    protected UUID ownerUUID;

    protected PowerEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER_ID, -1);
    }

    public void setOwner(@Nullable Entity owner) {
        if (owner == null) {
            ownerUUID = null;
            entityData.set(OWNER_ID, -1);
        } else {
            ownerUUID = owner.getUUID();
            entityData.set(OWNER_ID, owner.getId());
        }
    }

    @Nullable
    public Entity getOwner() {
        if (level() instanceof ServerLevel sl) {
            return ownerUUID == null ? null : sl.getEntity(ownerUUID);
        }
        int id = entityData.get(OWNER_ID);
        return id < 0 ? null : level().getEntity(id);
    }

    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    /** Keep the owner rooted in place while channeling. */
    protected void rootOwner(@Nullable Entity owner) {
        if (owner instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 10, false, false, false));
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public static float easeOut(float x) {
        x = Mth.clamp(x, 0f, 1f);
        float i = 1f - x;
        return 1f - i * i * i;
    }
}
