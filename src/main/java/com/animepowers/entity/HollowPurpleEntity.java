package com.animepowers.entity;

import com.animepowers.config.PowersConfig;
import com.animepowers.power.PowerUtil;
import net.minecraft.ChatFormatting;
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

/** Blue + Red merge into Purple, then it flies forward erasing everything. */
public class HollowPurpleEntity extends PowerEntity {
    public static final int CHARGE = 50;
    public static final int MERGE = 12;
    public static final int FLIGHT = 70;

    private Vec3 dir = Vec3.ZERO;

    public HollowPurpleEntity(EntityType<? extends HollowPurpleEntity> type, Level level) {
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

        if (t < CHARGE + MERGE) {
            if (owner instanceof LivingEntity le && le.isAlive()) {
                Vec3 look = le.getLookAngle();
                setPos(le.getEyePosition().add(look.scale(3.0)));
                PowerUtil.aim(this, look);
                dir = look;
                rootOwner(owner);
            } else {
                discard();
                return;
            }
            if (t == 1) {
                PowerUtil.title(sl, position(), 48, Component.literal("Lapse: BLUE").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), null, 2, 22, 4);
                PowerUtil.sound(sl, position(), SoundEvents.BEACON_ACTIVATE, 3.0f, 1.6f);
            }
            if (t == 22) {
                PowerUtil.title(sl, position(), 48, Component.literal("Reversal: RED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), null, 2, 22, 4);
                PowerUtil.sound(sl, position(), SoundEvents.BEACON_POWER_SELECT, 3.0f, 0.7f);
            }
            if (t == CHARGE) {
                PowerUtil.title(sl, position(), 64, Component.literal("HOLLOW: PURPLE").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), null, 0, 40, 15);
                PowerUtil.sound(sl, position(), SoundEvents.WARDEN_SONIC_BOOM, 5.0f, 0.8f);
                PowerUtil.sound(sl, position(), SoundEvents.END_PORTAL_SPAWN, 3.0f, 1.5f);
                PowerUtil.flash(sl, position(), 64, 0xB0E0B0FF, 10);
                PowerUtil.shake(sl, position(), 64, 0.6f, 16);
            }
            return;
        }

        if (t == CHARGE + MERGE) {
            PowerUtil.sound(sl, position(), SoundEvents.TRIDENT_THUNDER, 5.0f, 0.5f);
            PowerUtil.shake(sl, position(), 64, 0.8f, 40);
        }
        if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 0, 1);
        setPos(position().add(dir.scale(1.6)));

        Vec3 pos = position();
        if (PowersConfig.DESTROY_TERRAIN.get()) {
            PowerUtil.carve(sl, blockPosition(), 3.4, -1);
        }
        if (t % 3 == 0) {
            AABB box = new AABB(pos, pos).inflate(5);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                if (PowerUtil.isOwnerAlly(e, ownerUUID)) continue;
                if (e.position().add(0, e.getBbHeight() * 0.5, 0).distanceTo(pos) > 4.4) continue;
                e.invulnerableTime = 0;
                e.hurt(sl.damageSources().indirectMagic(this, owner), 24.0f);
            }
        }
        if (t % 10 == 0) PowerUtil.sound(sl, pos, SoundEvents.BEACON_AMBIENT, 4.0f, 0.5f);

        if (t > CHARGE + MERGE + FLIGHT) {
            PowerUtil.sound(sl, pos, SoundEvents.GENERIC_EXPLODE, 4.0f, 0.7f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            discard();
        }
    }

    private void clientFx() {
        int t = tickCount;
        for (int i = 0; i < 3; i++) {
            level().addParticle(ParticleTypes.REVERSE_PORTAL, getX() + random.nextGaussian() * 1.4, getY() + random.nextGaussian() * 1.4,
                    getZ() + random.nextGaussian() * 1.4, 0, 0, 0);
        }
        if (t > CHARGE) {
            level().addParticle(ParticleTypes.END_ROD, getX() + random.nextGaussian(), getY() + random.nextGaussian(), getZ() + random.nextGaussian(), 0, 0, 0);
        }
    }
}
