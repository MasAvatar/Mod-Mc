package com.animepowers.client;

import com.animepowers.power.PowerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class ClientHud {
    private ClientHud() {}

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // full-screen flash
        if (ClientState.flashTicks > 0) {
            float k = ClientState.flashTicks / (float) ClientState.flashTotal;
            int baseA = (ClientState.flashColor >>> 24) & 255;
            int a = (int) (baseA * k);
            g.fill(0, 0, w, h, (a << 24) | (ClientState.flashColor & 0xFFFFFF));
        }

        if (mc.options.hideGui) return;

        Font font = mc.font;
        int idx = Math.floorMod(ClientState.selected, PowerType.values().length);
        PowerType p = PowerType.byIndex(idx);
        long left = ClientState.cooldownEnd[idx] - mc.level.getGameTime();

        int bw = 150, bh = 30;
        int x = w - bw - 8, y = h - bh - 8;
        g.fill(x, y, x + bw, y + bh, 0x99000000);
        g.fill(x, y, x + 3, y + bh, 0xFF000000 | p.color);
        g.drawString(font, p.displayName(), x + 8, y + 4, 0xFF000000 | p.color, true);

        int barX = x + 8, barY = y + 18, barW = bw - 16;
        g.fill(barX, barY, barX + barW, barY + 5, 0xFF222222);
        if (left > 0) {
            float ratio = 1f - left / (float) Math.max(1, ClientState.cooldownTotal[idx]);
            g.fill(barX, barY, barX + (int) (barW * ratio), barY + 5, 0xFF777777);
            g.drawString(font, Component.literal(String.format("%.1fs", left / 20f)), x + bw - 34, y + 4, 0xFFAAAAAA, true);
        } else {
            g.fill(barX, barY, barX + barW, barY + 5, 0xFF000000 | p.color);
        }
    }
}
