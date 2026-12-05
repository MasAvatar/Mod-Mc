package com.animepowers.registry;

import com.animepowers.AnimePowersMod;
import com.animepowers.entity.AtomicBlastEntity;
import com.animepowers.entity.HollowPurpleEntity;
import com.animepowers.entity.KamehamehaEntity;
import com.animepowers.entity.KnifeEntity;
import com.animepowers.entity.ShadowSoldierEntity;
import com.animepowers.entity.ShockwaveEntity;
import com.animepowers.entity.TimeClockEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AnimePowersMod.MODID);

    public static final RegistryObject<EntityType<AtomicBlastEntity>> ATOMIC = fx("atomic_blast", AtomicBlastEntity::new);
    public static final RegistryObject<EntityType<HollowPurpleEntity>> HOLLOW_PURPLE = fx("hollow_purple", HollowPurpleEntity::new);
    public static final RegistryObject<EntityType<KamehamehaEntity>> KAMEHAMEHA = fx("kamehameha", KamehamehaEntity::new);
    public static final RegistryObject<EntityType<ShockwaveEntity>> SHOCKWAVE = fx("shockwave", ShockwaveEntity::new);
    public static final RegistryObject<EntityType<TimeClockEntity>> TIME_CLOCK = fx("time_clock", TimeClockEntity::new);
    public static final RegistryObject<EntityType<KnifeEntity>> KNIFE = fx("knife", KnifeEntity::new);

    public static final RegistryObject<EntityType<ShadowSoldierEntity>> SHADOW_SOLDIER = ENTITIES.register("shadow_soldier",
            () -> EntityType.Builder.<ShadowSoldierEntity>of(ShadowSoldierEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("shadow_soldier"));

    private static <T extends Entity> RegistryObject<EntityType<T>> fx(String name, EntityType.EntityFactory<T> factory) {
        return ENTITIES.register(name, () -> EntityType.Builder.<T>of(factory, MobCategory.MISC)
                .sized(0.5f, 0.5f)
                .noSave()
                .noSummon()
                .fireImmune()
                .clientTrackingRange(16)
                .updateInterval(1)
                .build(name));
    }

    private ModEntities() {}
}
