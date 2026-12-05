package com.animepowers.client.gui;

import com.animepowers.client.ClientKeys;
import com.animepowers.client.ClientState;
import com.animepowers.network.Net;
import com.animepowers.network.Packets;
import com.animepowers.power.PowerType;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

import java.util.List;

/** Radial menu to pick a power. */
public class PowerWheelScreen extends Screen {
    private static final float INNER = 50f;
    private static final float OUTER = 125f;

    private int hovered = -1;

    public PowerWheelScreen() {
        super(Component.translatable("gui.animepowers.wheel_title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x99060010);
        int cx = width / 2, cy = height / 2;
        PowerType[] all = PowerType.values();
        int n = all.length;

        double dx = mx - cx, dy = my - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        hovered = -1;
        if (dist > INNER * 0.5 && dist < OUTER + 60) {
            double ang = Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / n;
            ang = ((ang % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
            hovered = (int) (ang / (2 * Math.PI / n)) % n;
        }

        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < n; i++) {
            boolean hov = i == hovered;
            boolean sel = i == Math.floorMod(ClientState.selected, n);
            float outer = hov ? OUTER + 12 : OUTER;
            int a = hov ? 230 : (sel ? 190 : 130);
            slice(bb, m, cx, cy, i, n, INNER, outer, all[i].color, a);
            if (sel) slice(bb, m, cx, cy, i, n, outer, outer + 4, all[i].color, 255);
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();

        // labels
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + i * 2 * Math.PI / n;
            float rr = (INNER + OUTER) / 2f + (i == hovered ? 6 : 0);
            int tx = cx + (int) (Math.cos(a) * rr);
            int ty = cy + (int) (Math.sin(a) * rr);
            g.drawCenteredString(font, all[i].displayName(), tx, ty - 4, i == hovered ? 0xFFFFFF : 0xE8E8E8);
        }

        // centre: description of the hovered (or selected) power
        PowerType shown = all[hovered >= 0 ? hovered : Math.floorMod(ClientState.selected, n)];
        g.drawCenteredString(font, shown.displayName(), cx, cy - 18, 0xFF000000 | shown.color);
        List<FormattedCharSequence> lines = font.split(shown.description(), 220);
        int ly = Math.min(cy + 142, height - 14 - 10 * 4);
        for (FormattedCharSequence l : lines) {
            g.drawCenteredString(font, l, cx, ly, 0xFFDDDDDD);
            ly += 10;
        }
        g.drawCenteredString(font, Component.translatable("gui.animepowers.hint"), cx, height - 16, 0xFF9999AA);
        super.render(g, mx, my, pt);
    }

    private static final int OUTER_TEXT_OFFSET = 150;

    private static void slice(BufferBuilder bb, Matrix4f m, int cx, int cy, int i, int n, float r0, float r1, int rgb, int alpha) {
        double center = -Math.PI / 2 + i * 2 * Math.PI / n;
        double half = Math.PI / n * 0.94;
        int steps = 14;
        int r = (rgb >> 16) & 255, gr = (rgb >> 8) & 255, b = rgb & 255;
        for (int s = 0; s < steps; s++) {
            double a0 = center - half + (2 * half) * s / steps;
            double a1 = center - half + (2 * half) * (s + 1) / steps;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            bb.vertex(m, cx + c0 * r0, cy + s0 * r0, 0).color(r, gr, b, alpha).endVertex();
            bb.vertex(m, cx + c0 * r1, cy + s0 * r1, 0).color(r, gr, b, alpha).endVertex();
            bb.vertex(m, cx + c1 * r1, cy + s1 * r1, 0).color(r, gr, b, alpha).endVertex();
            bb.vertex(m, cx + c1 * r0, cy + s1 * r0, 0).color(r, gr, b, alpha).endVertex();
        }
    }

    private void choose(int index, boolean use) {
        ClientState.selected = index;
        if (use) {
            Net.CHANNEL.sendToServer(new Packets.C2SUse(index));
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hovered >= 0) {
            choose(hovered, button == 1);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ClientKeys.OPEN.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_8) {
            int idx = key - InputConstants.KEY_1;
            if (idx < PowerType.values().length) {
                choose(idx, false);
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new PowerWheelScreen());
    }
}
