package com.animepowers.client;

import com.animepowers.network.Packets;
import com.animepowers.power.TimeStopManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Entry points called from network packets on the client. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void cooldown(int index, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || index < 0 || index >= ClientState.cooldownEnd.length) return;
        ClientState.cooldownEnd[index] = mc.level.getGameTime() + ticks;
        ClientState.cooldownTotal[index] = Math.max(1, ticks);
    }

    public static void timeStop(Packets.S2CTimeStop m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        TimeStopManager.addClientZone(m.owner, mc.level.dimension(), new Vec3(m.x, m.y, m.z), m.radius, m.ticks, m.sakuya);
    }

    public static void fx(Packets.S2CFx m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        switch (m.kind) {
            case Packets.S2CFx.SHAKE -> {
                float amp = m.a / 100f;
                if (m.b >= ClientState.shakeTicks || amp > ClientState.shakeAmp) {
                    ClientState.shakeAmp = amp;
                    ClientState.shakeTicks = m.b;
                    ClientState.shakeTotal = Math.max(1, m.b);
                }
            }
            case Packets.S2CFx.FLASH -> {
                ClientState.flashColor = m.a;
                ClientState.flashTicks = m.b;
                ClientState.flashTotal = Math.max(1, m.b);
            }
            case Packets.S2CFx.POSE ->
                    ClientState.POSES.put(m.id, new long[]{m.a, mc.level.getGameTime() + m.b});
            default -> { }
        }
    }
}
