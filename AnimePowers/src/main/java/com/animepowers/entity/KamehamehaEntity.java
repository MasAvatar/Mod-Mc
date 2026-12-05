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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class KamehamehaEntity extends PowerEntity {
    public static final int CHARGE = 45;
    public static final int FIRE = 70;

    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(KamehamehaEntity.class, EntityDataSerializers.FLOAT);

    public KamehamehaEntity(EntityType<? extends KamehamehaEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LENGTH, 0f);
    }

    public float getBeamLength() { return entityData.get(LENGTH); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientFx();
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        Entity owner = getOwner();
        if (!(owner instanceof LivingEntity le) || !le.isAlive()) {
            discard();
            return;
        }
        Vec3 look = le.getLookAngle();
        setPos(le.getEyePosition().add(look.scale(1.3)).add(0, -0.25, 0));
        PowerUtil.aim(this, look);
        rootOwner(owner);

        int t = tickCount;
        if (t == 1) title(sl, "KA...", ChatFormatting.AQUA);
        if (t == 12) title(sl, "ME...", ChatFormatting.AQUA);
        if (t == 24) title(sl, "HA...", ChatFormatting.AQUA);
        if (t == 36) title(sl, "ME...", ChatFormatting.AQUA);
        if (t % 9 == 0 && t < CHARGE) {
            PowerUtil.sound(sl, position(), SoundEvents.BEACON_AMBIENT, 2.5f, 0.6f + t / 60f);
            PowerUtil.shake(sl, position(), 48, 0.1f + 0.3f * t / CHARGE, 12);
        }
        if (t == CHARGE) {
            PowerUtil.title(sl, position(), 64, Component.literal("HAAAAAA!!!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), null, 0, 30, 12);
            PowerUtil.sound(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 6.0f, 0.7f);
            PowerUtil.sound(sl, position(), SoundEvents.GENERIC_EXPLODE, 4.0f, 0.8f);
            PowerUtil.flash(sl, position(), 64, 0x9060D8FF, 10);
        }
        if (t >= CHARGE) fire(sl, le, look);
        if (t > CHARGE + FIRE) discard();
    }

    private void title(ServerLevel sl, String text, ChatFormatting color) {
        PowerUtil.title(sl, position(), 48, Component.literal(text).withStyle(color, ChatFormatting.BOLD), null, 1, 12, 2);
    }

    private void fire(ServerLevel sl, LivingEntity owner, Vec3 look) {
        Vec3 from = position();
        Vec3 to = from.add(look.scale(64));
        BlockHitResult br = sl.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hitBlock = br.getType() != HitResult.Type.MISS;
        Vec3 end = hitBlock ? br.getLocation() : to;
        entityData.set(LENGTH, (float) from.distanceTo(end));

        if (tickCount % 2 == 0) {
            AABB box = new AABB(from, end).inflate(2);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                if (PowerUtil.isOwnerAlly(e, ownerUUID)) continue;
                AABB bb = e.getBoundingBox().inflate(1.1);
                if (bb.contains(from) || bb.clip(from, end).isPresent()) {
                    e.invulnerableTime = 0;
                    e.hurt(sl.damageSources().indirectMagic(this, owner), 7.0f);
                    e.setDeltaMovement(e.getDeltaMovement().add(look.scale(0.35)));
                    e.hurtMarked = true;
                }
            }
        }
        if (hitBlock) {
            if (PowersConfig.DESTROY_TERRAIN.get() && tickCount % 2 == 0) {
                Vec3 c = end.add(look.scale(0.8));
                PowerUtil.carve(sl, net.minecraft.core.BlockPos.containing(c), 2.7, -1);
            }
            if (tickCount % 4 == 0) {
                sl.sendParticles(ParticleTypes.EXPLOSION, end.x, end.y, end.z, 2, 0.8, 0.8, 0.8, 0);
                PowerUtil.sound(sl, end, SoundEvents.GENERIC_EXPLODE, 2.0f, 1.0f);
            }
        }
        if (tickCount % 6 == 0) PowerUtil.shake(sl, from, 48, 0.35f, 8);
    }

    private void clientFx() {
        int t = tickCount;
        double x = getX(), y = getY(), z = getZ();
        if (t < CHARGE) {
            for (int i = 0; i < 4; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double b = random.nextDouble() * Math.PI - Math.PI / 2;
                double r = 2.5;
                double dx = Math.cos(a) * Math.cos(b), dy = Math.sin(b), dz = Math.sin(a) * Math.cos(b);
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, x + dx * r, y + dy * r, z + dz * r, -dx * 0.2, -dy * 0.2, -dz * 0.2);
            }
        } else {
            double yaw = Math.toRadians(getYRot());
            double pitch = Math.toRadians(getXRot());
            Vec3 d = new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
            float len = getBeamLength();
            for (int i = 0; i < 4; i++) {
                double s = random.nextDouble() * len;
                level().addParticle(ParticleTypes.END_ROD, x + d.x * s + random.nextGaussian() * 0.6, y + d.y * s + random.nextGaussian() * 0.6,
                        z + d.z * s + random.nextGaussian() * 0.6, d.x * 0.3, d.y * 0.3, d.z * 0.3);
            }
            if (len > 1) {
                level().addParticle(ParticleTypes.CLOUD, x + d.x * len + random.nextGaussian(), y + d.y * len + random.nextGaussian(),
                        z + d.z * len + random.nextGaussian(), 0, 0.2, 0);
            }
        }
    }
}
