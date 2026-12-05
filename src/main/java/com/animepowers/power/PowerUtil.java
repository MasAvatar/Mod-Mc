package com.animepowers.power;

import com.animepowers.entity.ShadowSoldierEntity;
import com.animepowers.network.Net;
import com.animepowers.network.Packets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** Small helpers shared by every power. */
public final class PowerUtil {
    private PowerUtil() {}

    public static void title(ServerLevel level, Vec3 pos, double range, Component title, @Nullable Component sub,
                             int fadeIn, int stay, int fadeOut) {
        double r2 = range * range;
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(pos) > r2) continue;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sub == null ? Component.empty() : sub));
            p.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }

    public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void shake(ServerLevel level, Vec3 pos, double range, float intensity, int ticks) {
        Net.sendNear(level, pos, range, new Packets.S2CFx(Packets.S2CFx.SHAKE, new UUID(0, 0), (int) (intensity * 100f), ticks));
    }

    public static void flash(ServerLevel level, Vec3 pos, double range, int argb, int ticks) {
        Net.sendNear(level, pos, range, new Packets.S2CFx(Packets.S2CFx.FLASH, new UUID(0, 0), argb, ticks));
    }

    /** pose 1 = both arms up, pose 2 = beam stance (arms forward). */
    public static void pose(Entity e, int pose, int ticks) {
        Net.sendTrackingAndSelf(e, new Packets.S2CFx(Packets.S2CFx.POSE, e.getUUID(), pose, ticks));
    }

    /** Orients an entity so its local +Z axis points along d (yaw = atan2(dx, dz)). */
    public static void aim(Entity e, Vec3 d) {
        if (d.lengthSqr() < 1.0E-6) return;
        float yaw = (float) (Mth.atan2(d.x, d.z) * (180.0 / Math.PI));
        float pitch = (float) (Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (180.0 / Math.PI));
        e.setYRot(yaw);
        e.setXRot(pitch);
        e.yRotO = yaw;
        e.xRotO = pitch;
    }

    public static DamageSource attack(ServerLevel level, @Nullable Entity owner, Entity direct) {
        if (owner instanceof Player p) return level.damageSources().playerAttack(p);
        if (owner instanceof LivingEntity le) return level.damageSources().mobAttack(le);
        return level.damageSources().indirectMagic(direct, owner);
    }

    public static boolean isOwnerAlly(Entity e, @Nullable UUID owner) {
        if (owner == null) return false;
        if (e.getUUID().equals(owner)) return true;
        return e instanceof ShadowSoldierEntity s && owner.equals(s.getOwnerUUID());
    }

    /** Removes every breakable block with innerRadius < distance <= outerRadius from the centre (innerRadius < 0 = full sphere). */
    public static void carve(ServerLevel level, BlockPos center, double outerRadius, double innerRadius) {
        int r = (int) Math.ceil(outerRadius);
        double o2 = outerRadius * outerRadius;
        double i2 = innerRadius < 0 ? -1 : innerRadius * innerRadius;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int xz = dx * dx + dz * dz;
                if (xz > o2) continue;
                for (int dy = -r; dy <= r; dy++) {
                    double d2 = xz + dy * dy;
                    if (d2 > o2 || d2 <= i2) continue;
                    mp.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (mp.getY() < level.getMinBuildHeight() || mp.getY() >= level.getMaxBuildHeight()) continue;
                    if (!level.isLoaded(mp)) continue;
                    BlockState st = level.getBlockState(mp);
                    if (st.isAir()) continue;
                    if (st.getDestroySpeed(level, mp) < 0) continue; // bedrock etc.
                    level.setBlock(mp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }
}
