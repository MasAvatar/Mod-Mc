package com.animepowers.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/** Loyal summoned soldier (Shadow Army). */
public class ShadowSoldierEntity extends PathfinderMob {
    private static final int LIFETIME = 20 * 60;

    @Nullable
    private UUID ownerUUID;
    private int life = 0;

    public ShadowSoldierEntity(EntityType<? extends ShadowSoldierEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public void setOwner(@Nullable LivingEntity owner) {
        this.ownerUUID = owner == null ? null : owner.getUUID();
    }

    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    @Nullable
    public LivingEntity getOwner() {
        if (ownerUUID != null && level() instanceof ServerLevel sl && sl.getEntity(ownerUUID) instanceof LivingEntity le) {
            return le;
        }
        return null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(2, new FollowOwnerGoal());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0f));
        targetSelector.addGoal(1, new AssistOwnerGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                e -> !(e instanceof ShadowSoldierEntity)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity().getUUID().equals(ownerUUID)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl) {
            life++;
            if (life > LIFETIME || (ownerUUID != null && sl.getEntity(ownerUUID) == null)) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.05);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1, getZ(), 20, 0.3, 0.8, 0.3, 0.05);
                discard();
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.03, 0);
            }
            if (random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.02, 0);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUUID != null) tag.putUUID("Owner", ownerUUID);
        tag.putInt("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) ownerUUID = tag.getUUID("Owner");
        life = tag.getInt("Life");
    }

    private class FollowOwnerGoal extends Goal {
        FollowOwnerGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity o = getOwner();
            return o != null && getTarget() == null && distanceToSqr(o) > 36.0;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity o = getOwner();
            return o != null && getTarget() == null && distanceToSqr(o) > 9.0;
        }

        @Override
        public void tick() {
            LivingEntity o = getOwner();
            if (o == null) return;
            if (distanceToSqr(o) > 28.0 * 28.0) {
                moveTo(o.getX(), o.getY(), o.getZ(), getYRot(), getXRot());
                getNavigation().stop();
            } else {
                getNavigation().moveTo(o, 1.3);
            }
        }
    }

    private static class AssistOwnerGoal extends TargetGoal {
        private final ShadowSoldierEntity soldier;
        private LivingEntity wanted;

        AssistOwnerGoal(ShadowSoldierEntity soldier) {
            super(soldier, false);
            this.soldier = soldier;
            setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            LivingEntity owner = soldier.getOwner();
            if (owner == null) return false;
            LivingEntity t = owner.getLastHurtByMob();
            if (t == null || !t.isAlive()) t = owner.getLastHurtMob();
            if (t == null || !t.isAlive() || t == owner || t instanceof ShadowSoldierEntity) return false;
            if (!canAttack(t, TargetingConditions.DEFAULT)) return false;
            wanted = t;
            return true;
        }

        @Override
        public void start() {
            soldier.setTarget(wanted);
            super.start();
        }
    }
}
