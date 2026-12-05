package com.animepowers.client;

import com.animepowers.AnimePowersMod;
import com.animepowers.client.render.FxRenderers;
import com.animepowers.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Mod-bus client setup: renderers, key mappings, HUD overlay. */
@Mod.EventBusSubscriber(modid = AnimePowersMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ATOMIC.get(), FxRenderers.Atomic::new);
        event.registerEntityRenderer(ModEntities.HOLLOW_PURPLE.get(), FxRenderers.Purple::new);
        event.registerEntityRenderer(ModEntities.KAMEHAMEHA.get(), FxRenderers.Kame::new);
        event.registerEntityRenderer(ModEntities.SHOCKWAVE.get(), FxRenderers.Shock::new);
        event.registerEntityRenderer(ModEntities.TIME_CLOCK.get(), FxRenderers.Clock::new);
        event.registerEntityRenderer(ModEntities.KNIFE.get(), FxRenderers.Knife::new);
        event.registerEntityRenderer(ModEntities.SHADOW_SOLDIER.get(), FxRenderers.Shadow::new);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ClientKeys.OPEN);
        event.register(ClientKeys.USE);
        event.register(ClientKeys.NEXT);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("power_hud", (gui, g, partialTick, w, h) -> ClientHud.render(g, w, h));
    }
}
