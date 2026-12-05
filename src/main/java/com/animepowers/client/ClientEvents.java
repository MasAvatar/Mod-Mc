package com.animepowers.client;

import com.animepowers.AnimePowersMod;
import com.animepowers.client.gui.PowerWheelScreen;
import com.animepowers.network.Net;
import com.animepowers.network.Packets;
import com.animepowers.power.PowerType;
import com.animepowers.power.TimeStopManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** Forge-bus client events: keys, camera shake, shaders, player poses. */
@Mod.EventBusSubscriber(modid = AnimePowersMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final ResourceLocation INVERT = new ResourceLocation("shaders/post/invert.json");
    private static final ResourceLocation DESATURATE = new ResourceLocation("shaders/post/desaturate.json");
    private static final Random RAND = new Random();

    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (ClientState.shaderOn) {
                mc.gameRenderer.shutdownEffect();
            }
            ClientState.shaderOn = false;
            ClientState.reset();
            TimeStopManager.clearClient();
            return;
        }

        TimeStopManager.tickClient();
        if (ClientState.shakeTicks > 0) ClientState.shakeTicks--;
        if (ClientState.flashTicks > 0) ClientState.flashTicks--;

        while (ClientKeys.OPEN.consumeClick()) {
            if (mc.screen == null) PowerWheelScreen.open();
        }
        while (ClientKeys.NEXT.consumeClick()) {
            if (mc.screen == null) {
                ClientState.selected = (ClientState.selected + 1) % PowerType.values().length;
                mc.player.displayClientMessage(PowerType.byIndex(ClientState.selected).displayName(), true);
            }
        }
        while (ClientKeys.USE.consumeClick()) {
            if (mc.screen == null) usePower(mc);
        }

        // Time stop view: inversion flash, then desaturated world (for victims of somebody else's time stop)
        boolean frozen = TimeStopManager.isPlayerFrozenClient(mc.player);
        if (frozen && !ClientState.shaderOn) {
            ClientState.shaderOn = true;
            ClientState.invertTicks = 7;
            mc.gameRenderer.loadEffect(INVERT);
        } else if (frozen && ClientState.invertTicks > 0) {
            if (--ClientState.invertTicks == 0) mc.gameRenderer.loadEffect(DESATURATE);
        } else if (!frozen && ClientState.shaderOn) {
            ClientState.shaderOn = false;
            ClientState.invertTicks = 0;
            mc.gameRenderer.shutdownEffect();
        }
    }

    private static void usePower(Minecraft mc) {
        int idx = Math.floorMod(ClientState.selected, PowerType.values().length);
        long left = ClientState.cooldownEnd[idx] - mc.level.getGameTime();
        if (left > 0) {
            mc.player.displayClientMessage(Component.translatable("msg.animepowers.cooldown",
                    PowerType.byIndex(idx).displayName(), (left + 19) / 20).withStyle(ChatFormatting.RED), true);
            return;
        }
        Net.CHANNEL.sendToServer(new Packets.C2SUse(idx));
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ClientState.shakeTicks <= 0) return;
        float k = ClientState.shakeTicks / (float) ClientState.shakeTotal;
        float amp = ClientState.shakeAmp * k * 3.0f;
        event.setPitch(event.getPitch() + (RAND.nextFloat() - 0.5f) * amp);
        event.setYaw(event.getYaw() + (RAND.nextFloat() - 0.5f) * amp);
        event.setRoll(event.getRoll() + (RAND.nextFloat() - 0.5f) * amp * 1.5f);
    }

    /** Applies power poses (arms up / beam stance) to the player model right before rendering. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof Player player)) return;
        long[] info = ClientState.POSES.get(player.getUUID());
        if (info == null) return;
        if (player.level().getGameTime() > info[1]) {
            ClientState.POSES.remove(player.getUUID());
            return;
        }
        if (event.getRenderer().getModel() instanceof HumanoidModel<?> model) {
            if (info[0] == 1) {
                model.rightArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
                model.leftArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
            } else if (info[0] == 2) {
                model.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
                model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
            }
        }
    }
}
