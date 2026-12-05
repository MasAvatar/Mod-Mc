package com.animepowers.power;

import com.animepowers.entity.KnifeEntity;
import com.animepowers.entity.PowerEntity;
import com.animepowers.entity.ShadowSoldierEntity;
import com.animepowers.network.Net;
import com.animepowers.network.Packets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Time stop bubbles. The same Zone class lives on the server (real freezing, damage storing)
 * and on the client (visual freezing so frozen mobs do not keep animating).
 */
public final class TimeStopManager {
    private static final List<Zone> SERVER = new ArrayList<>();
    private static final List<Zone> CLIENT = new ArrayList<>();

    private TimeStopManager() {}

    public static final class Zone {
        public final UUID owner;
        public final ResourceKey<Level> dim;
        public final Vec3 center;
        public final double radius;
        public final boolean sakuya;
        public int ticksLeft;
        public int hits;

        private final Map<UUID, Vec3> frozenPos = new HashMap<>();
        private final Map<UUID, Vec3> frozenMotion = new HashMap<>();
        private final Map<UUID, Float> storedDamage = new HashMap<>();

        Zone(UUID owner, ResourceKey<Level> dim, Vec3 center, double radius, int ticks, boolean sakuya) {
            this.owner = owner;
            this.dim = dim;
            this.center = center;
            this.radius = radius;
            this.ticksLeft = ticks;
            this.sakuya = sakuya;
        }

        public boolean isImmune(Entity e) {
            if (e.getUUID().equals(owner)) return true;
            if (e instanceof PowerEntity || e instanceof KnifeEntity) return true;
            if (e instanceof ShadowSoldierEntity s && owner.equals(s.getOwnerUUID())) return true;
            if (e instanceof Projectile p && p.getOwner() != null && owner.equals(p.getOwner().getUUID())) return true;
            return e instanceof Player pl && pl.isSpectator();
        }

        public boolean contains(Entity e) {
            return e.level().dimension().equals(dim) && !isImmune(e)
                    && e.position().distanceToSqr(center) <= radius * radius;
        }

        /** Called when the owner hits a frozen entity: damage is stored and released later. */
        public void store(ServerLevel level, Entity victim, float amount, Entity attacker) {
            storedDamage.merge(victim.getUUID(), amount, Float::sum);
            hits++;
            level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(),
                    12, 0.3, 0.4, 0.3, 0.4);
            PowerUtil.sound(level, victim.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 0.8f + level.random.nextFloat() * 0.5f);
            if (!sakuya && attacker instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal("MUDA x" + hits + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            }
        }

        void tickEntities(ServerLevel level) {
            double r2 = radius * radius;
            AABB box = new AABB(center, center).inflate(radius);
            List<Entity> list = level.getEntities((Entity) null, box,
                    e -> e.isAlive() && !isImmune(e) && e.position().distanceToSqr(center) <= r2);
            for (Entity e : list) {
                if (e instanceof Player p) {
                    // players cannot be "tick cancelled": hold them in place instead
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 10, false, false, false));
                    Vec3 v = p.getDeltaMovement();
                    p.setDeltaMovement(0, Math.min(0, v.y), 0);
                    p.hurtMarked = true;
                } else if (!(e instanceof LivingEntity)) {
                    Vec3 pos = frozenPos.computeIfAbsent(e.getUUID(), k -> e.position());
                    frozenMotion.computeIfAbsent(e.getUUID(), k -> e.getDeltaMovement());
                    e.setPos(pos.x, pos.y, pos.z);
                    e.setDeltaMovement(Vec3.ZERO);
                    if (e instanceof PrimedTnt tnt) tnt.setFuse(tnt.getFuse() + 1);
                }
            }
        }

        void release(ServerLevel level) {
            for (Map.Entry<UUID, Vec3> en : frozenMotion.entrySet()) {
                Entity e = level.getEntity(en.getKey());
                if (e != null) {
                    e.setDeltaMovement(en.getValue());
                    e.hurtMarked = true;
                }
            }
            Entity ownerEntity = level.getEntity(owner);
            for (Map.Entry<UUID, Float> en : storedDamage.entrySet()) {
                Entity e = level.getEntity(en.getKey());
                if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;
                float dmg = en.getValue();
                DamageSource src = PowerUtil.attack(level, ownerEntity, ownerEntity != null ? ownerEntity : le);
                le.invulnerableTime = 0;
                le.hurt(src, dmg);
                if (ownerEntity != null) {
                    le.knockback(Math.min(3.0, 0.5 + dmg * 0.08), ownerEntity.getX() - le.getX(), ownerEntity.getZ() - le.getZ());
                }
                level.sendParticles(ParticleTypes.EXPLOSION, le.getX(), le.getY() + le.getBbHeight() * 0.5, le.getZ(), 2, 0.3, 0.3, 0.3, 0);
                level.sendParticles(ParticleTypes.CRIT, le.getX(), le.getY() + le.getBbHeight() * 0.5, le.getZ(), 40, 0.5, 0.6, 0.5, 0.9);
            }
            if (!storedDamage.isEmpty()) {
                PowerUtil.sound(level, center, SoundEvents.GENERIC_EXPLODE, 1.5f, 1.4f);
                PowerUtil.sound(level, center, SoundEvents.PLAYER_ATTACK_STRONG, 2.0f, 0.6f);
            }
            PowerUtil.sound(level, center, SoundEvents.BEACON_DEACTIVATE, 3.0f, 1.2f);
            PowerUtil.flash(level, center, radius + 32, sakuya ? 0x7080C8FF : 0x70FFF0B0, 8);
            if (!sakuya) {
                PowerUtil.title(level, center, radius, Component.literal("TOKI WA UGOKIDASU").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                        null, 0, 25, 10);
            }
            frozenPos.clear();
            frozenMotion.clear();
            storedDamage.clear();
        }
    }

    // ---------------------------------------------------------------- server

    public static Zone start(ServerLevel level, ServerPlayer owner, Vec3 center, double radius, int ticks, boolean sakuya) {
        for (Iterator<Zone> it = SERVER.iterator(); it.hasNext(); ) {
            Zone old = it.next();
            if (old.owner.equals(owner.getUUID())) {
                it.remove();
                old.release(level);
            }
        }
        Zone z = new Zone(owner.getUUID(), level.dimension(), center, radius, ticks, sakuya);
        SERVER.add(z);
        Net.sendNear(level, center, radius + 96, new Packets.S2CTimeStop(owner.getUUID(), center, radius, ticks, sakuya));
        return z;
    }

    public static void tickServer(ServerLevel level) {
        if (SERVER.isEmpty()) return;
        for (Iterator<Zone> it = SERVER.iterator(); it.hasNext(); ) {
            Zone z = it.next();
            if (!z.dim.equals(level.dimension())) continue;
            z.tickEntities(level);
            if (--z.ticksLeft <= 0) {
                it.remove();
                z.release(level);
            }
        }
    }

    public static Zone zoneAt(Entity e) {
        for (Zone z : SERVER) {
            if (z.contains(e)) return z;
        }
        return null;
    }

    public static void clearServer() {
        SERVER.clear();
    }

    // ---------------------------------------------------------------- client

    public static void addClientZone(UUID owner, ResourceKey<Level> dim, Vec3 center, double radius, int ticks, boolean sakuya) {
        CLIENT.removeIf(z -> z.owner.equals(owner));
        CLIENT.add(new Zone(owner, dim, center, radius, ticks, sakuya));
    }

    public static void tickClient() {
        if (CLIENT.isEmpty()) return;
        CLIENT.removeIf(z -> --z.ticksLeft <= 0);
    }

    public static void clearClient() {
        CLIENT.clear();
    }

    /** True if this (client) player is inside somebody else's time stop. */
    public static boolean isPlayerFrozenClient(Player p) {
        for (Zone z : CLIENT) {
            if (z.contains(p)) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- both

    public static boolean isFrozen(Entity e) {
        List<Zone> list = e.level().isClientSide ? CLIENT : SERVER;
        if (list.isEmpty()) return false;
        for (Zone z : list) {
            if (z.contains(e)) return true;
        }
        return false;
    }
}
