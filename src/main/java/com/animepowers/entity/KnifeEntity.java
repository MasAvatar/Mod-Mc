package com.animepowers.entity;

import com.animepowers.power.PowerUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** Sakuya's silver knife: hovers in frozen time, then flies at full speed. */
public class KnifeEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(KnifeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 3.2;

    private Vec3 aim = new Vec3(0, 0, 1);
    private int delay = 60;
    private int life = 70;

    public KnifeEntity(EntityType<? extends KnifeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FLYING, false);
    }

    public boolean isFlying() { return entityData.get(FLYING); }

    public void setup(Vec3 aim, int delay) {
        this.aim = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        this.delay = delay;
        PowerUtil.aim(this, this.aim);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        if (!super.canHitEntity(e)) return false;
        Entity owner = getOwner();
        if (owner != null && PowerUtil.isOwnerAlly(e, owner.getUUID())) return false;
        return !(e instanceof PowerEntity) && !(e instanceof KnifeEntity);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (isFlying()) {
                level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
            } else if (random.nextInt(8) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX() + random.nextGaussian() * 0.15, getY() + random.nextGaussian() * 0.15,
                        getZ() + random.nextGaussian() * 0.15, 0, 0, 0);
            }
            return;
        }
        if (delay > 0) {
            if (--delay == 0) {
                entityData.set(FLYING, true);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8f, 1.6f);
            }
            return;
        }
        Vec3 vel = aim.scale(SPEED);
        setDeltaMovement(vel);
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
            onHit(hit);
            if (isRemoved()) return;
        }
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        if (--life <= 0) discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        target.invulnerableTime = 0;
        target.hurt(damageSources().thrown(this, getOwner()), 9.0f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.6f, 1.8f);
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.3);
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.2);
        }
        discard();
    }
}
