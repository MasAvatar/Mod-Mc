package com.animepowers.event;

import com.animepowers.AnimePowersMod;
import com.animepowers.entity.ShadowSoldierEntity;
import com.animepowers.power.PowerManager;
import com.animepowers.power.PowerType;
import com.animepowers.power.TimeStopManager;
import com.animepowers.registry.ModEntities;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;

public final class CommonEvents {
    private CommonEvents() {}

    /** Mod-bus events. */
    @Mod.EventBusSubscriber(modid = AnimePowersMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(ModEntities.SHADOW_SOLDIER.get(), ShadowSoldierEntity.createAttributes().build());
        }
    }

    /** Forge-bus (gameplay) events. */
    @Mod.EventBusSubscriber(modid = AnimePowersMod.MODID)
    public static final class ForgeBus {

        @SubscribeEvent
        public static void onLevelTick(TickEvent.LevelTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel sl) {
                TimeStopManager.tickServer(sl);
            }
        }

        /** Frozen mobs / animals do not tick at all (both on server and client). */
        @SubscribeEvent
        public static void onLivingTick(LivingEvent.LivingTickEvent event) {
            LivingEntity le = event.getEntity();
            if (le instanceof Player) return;
            if (TimeStopManager.isFrozen(le)) event.setCanceled(true);
        }

        /** While time is stopped, hits from the time stopper are stored and released when time resumes. */
        @SubscribeEvent
        public static void onAttack(LivingAttackEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide) return;
            TimeStopManager.Zone zone = TimeStopManager.zoneAt(victim);
            if (zone == null) return;
            Entity attacker = event.getSource().getEntity();
            if (attacker != null && attacker.getUUID().equals(zone.owner)) {
                event.setCanceled(true);
                zone.store((ServerLevel) victim.level(), victim, event.getAmount() * 1.5f, attacker);
            }
        }

        @SubscribeEvent
        public static void onServerStopped(ServerStoppedEvent event) {
            TimeStopManager.clearServer();
            PowerManager.clearAll();
        }

        @SubscribeEvent
        public static void onCommands(RegisterCommandsEvent event) {
            event.getDispatcher().register(Commands.literal("animepowers")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.literal("use")
                            .then(Commands.argument("power", StringArgumentType.word())
                                    .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                            Arrays.stream(PowerType.values()).map(t -> t.id), b))
                                    .executes(ctx -> {
                                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                                        PowerType t = PowerType.byId(StringArgumentType.getString(ctx, "power"));
                                        if (t == null) {
                                            ctx.getSource().sendFailure(Component.literal("Unknown power"));
                                            return 0;
                                        }
                                        PowerManager.activate(p, p.serverLevel(), t);
                                        return 1;
                                    })))
                    .then(Commands.literal("resetcooldown")
                            .executes(ctx -> {
                                PowerManager.resetCooldowns(ctx.getSource().getPlayerOrException());
                                ctx.getSource().sendSuccess(() -> Component.literal("Cooldowns reset"), false);
                                return 1;
                            })));
        }
    }
}
