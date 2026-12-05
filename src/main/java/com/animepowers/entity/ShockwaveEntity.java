package com.animepowers.entity;

import com.animepowers.config.PowersConfig;
import com.animepowers.power.PowerUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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

/** Serious Punch: short wind-up, then a forward cone shockwave. */
public class ShockwaveEntity extends PowerEntity {
    public static final int WINDUP = 16;
    public static final int LIFE = 56;
    public static final float MAX_RANGE = 38f;
    public static final float SPEED = 1.6f;

    private final Set<UUID> hit = new HashSet<>();
    private Vec3 dir = Vec3.ZERO;
    private Vec3 origin = Vec3.ZERO;
    private double lastRange = 0;

    public ShockwaveEntity(EntityType<? extends ShockwaveEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientFx();
            return;
        }
        ServerLevel sl = (ServerLevel) level();
        Entity owner = getOwner();
        int t = tickCount;

        if (t < WINDUP) {
            if (owner instanceof LivingEntity le && le.isAlive()) {
                Vec3 look = le.getLookAngle();
                setPos(le.getEyePosition().add(look.scale(0.8)));
                PowerUtil.aim(this, look);
                dir = look;
                rootOwner(owner);
            } else {
                discard();
                return;
            }
            if (t == 1) {
                PowerUtil.title(sl, position(), 48, Component.literal("SERIOUS PUNCH").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("Normal punch? No. Serious.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), 0, 20, 8);
                PowerUtil.sound(sl, position(), SoundEvents.BEACON_POWER_SELECT, 3.0f, 0.5f);
            }
            return;
        }

        int bt = t - WINDUP;
        if (bt == 0) {
            origin = position();
            PowerUtil.sound(sl, origin, SoundEvents.PLAYER_ATTACK_STRONG, 5.0f, 0.5f);
            PowerUtil.sound(sl, origin, SoundEvents.WARDEN_SONIC_BOOM, 6.0f, 0.6f);
            PowerUtil.sound(sl, origin, SoundEvents.GENERIC_EXPLODE, 5.0f, 0.6f);
            PowerUtil.flash(sl, origin, 64, 0xE0FFFFFF, 6);
            PowerUtil.shake(sl, origin, 64, 1.2f, 40);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, origin.x, origin.y, origin.z, 1, 0, 0, 0, 0);
        }
        if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 0, 1);

        double range = Math.min(MAX_RANGE, bt * SPEED);
        AABB box = new AABB(origin, origin).inflate(range + 4);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
            if (hit.contains(e.getUUID()) || PowerUtil.isOwnerAlly(e, ownerUUID)) continue;
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
            double d = rel.length();
            if (d > range || d < 1.0E-3) continue;
            if (rel.normalize().dot(dir) < 0.8) continue;
            hit.add(e.getUUID());
            e.hurt(PowerUtil.attack(sl, owner, this), 80.0f);
            e.setDeltaMovement(dir.scale(4.0).add(0, 0.9, 0));
            e.hurtMarked = true;
        }

        if (PowersConfig.DESTROY_TERRAIN.get() && range > lastRange) {
            for (double dd = lastRange; dd <= range; dd += 0.8) {
                Vec3 c = origin.add(dir.scale(dd));
                PowerUtil.carve(sl, BlockPos.containing(c), 1.6 + dd * 0.28, -1);
            }
        }
        lastRange = range;
        if (bt > LIFE - WINDUP) discard();
    }

    private void clientFx() {
        int t = tickCount;
        if (t < WINDUP) return;
        int bt = t - WINDUP;
        double yaw = Math.toRadians(getYRot());
        double pitch = Math.toRadians(getXRot());
        Vec3 d = new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        double range = Math.min(MAX_RANGE, bt * SPEED);
        for (int i = 0; i < 14; i++) {
            double s = random.nextDouble() * range;
            double spread = 1.0 + s * 0.28;
            level().addParticle(ParticleTypes.CLOUD, getX() + d.x * s + random.nextGaussian() * spread * 0.5,
                    getY() + d.y * s + random.nextGaussian() * spread * 0.5,
                    getZ() + d.z * s + random.nextGaussian() * spread * 0.5, d.x * 0.8, d.y * 0.8, d.z * 0.8);
        }
    }
}
