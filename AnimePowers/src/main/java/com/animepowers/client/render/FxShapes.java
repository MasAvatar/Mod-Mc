package com.animepowers.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Procedural geometry helpers. Shapes in "XY" lie in the local XY plane (normal = +Z). Colours are packed ARGB. */
public final class FxShapes {
    private static final float TAU = (float) (Math.PI * 2.0);
    private static final float DEG = (float) (Math.PI / 180.0);

    private FxShapes() {}

    public static int argb(float alpha, int rgb) {
        int a = (int) (Mth.clamp(alpha, 0f, 1f) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, int c) {
        vc.vertex(m, x, y, z).color((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255).endVertex();
    }

    /** Ellipsoid (sphere when rx = ry = rz). */
    public static void sphere(VertexConsumer vc, Matrix4f m, float rx, float ry, float rz, int stacks, int slices, int c) {
        if (((c >>> 24) & 255) == 0) return;
        for (int i = 0; i < stacks; i++) {
            float a0 = (float) Math.PI * (-0.5f + (float) i / stacks);
            float a1 = (float) Math.PI * (-0.5f + (float) (i + 1) / stacks);
            float y0 = Mth.sin(a0), y1 = Mth.sin(a1);
            float r0 = Mth.cos(a0), r1 = Mth.cos(a1);
            for (int j = 0; j < slices; j++) {
                float b0 = TAU * j / slices, b1 = TAU * (j + 1) / slices;
                float c0 = Mth.cos(b0), s0 = Mth.sin(b0), c1 = Mth.cos(b1), s1 = Mth.sin(b1);
                v(vc, m, rx * r0 * c0, ry * y0, rz * r0 * s0, c);
                v(vc, m, rx * r1 * c0, ry * y1, rz * r1 * s0, c);
                v(vc, m, rx * r1 * c1, ry * y1, rz * r1 * s1, c);
                v(vc, m, rx * r0 * c1, ry * y0, rz * r0 * s1, c);
            }
        }
    }

    /** Layered glowing ball: white core, coloured body, soft halo. */
    public static void glowBall(VertexConsumer vc, PoseStack ps, float x, float y, float z, float r, int rgb, float alpha) {
        ps.pushPose();
        ps.translate(x, y, z);
        Matrix4f m = ps.last().pose();
        sphere(vc, m, r * 0.45f, r * 0.45f, r * 0.45f, 10, 16, argb(alpha * 0.95f, 0xFFFFFF));
        sphere(vc, m, r * 0.75f, r * 0.75f, r * 0.75f, 10, 16, argb(alpha * 0.55f, rgb));
        sphere(vc, m, r, r, r, 10, 16, argb(alpha * 0.40f, rgb));
        sphere(vc, m, r * 1.55f, r * 1.55f, r * 1.55f, 10, 16, argb(alpha * 0.16f, rgb));
        ps.popPose();
    }

    public static void ringXY(VertexConsumer vc, Matrix4f m, float inner, float outer, int segs, int cInner, int cOuter) {
        for (int k = 0; k < segs; k++) {
            float a0 = TAU * k / segs, a1 = TAU * (k + 1) / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            v(vc, m, inner * c0, inner * s0, 0, cInner);
            v(vc, m, outer * c0, outer * s0, 0, cOuter);
            v(vc, m, outer * c1, outer * s1, 0, cOuter);
            v(vc, m, inner * c1, inner * s1, 0, cInner);
        }
    }

    public static void discXY(VertexConsumer vc, Matrix4f m, float radius, int segs, int cCenter, int cEdge) {
        ringXY(vc, m, 0f, radius, segs, cCenter, cEdge);
    }

    public static void lineXY(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float width, int c) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-5f) return;
        float nx = -dy / len * width * 0.5f, ny = dx / len * width * 0.5f;
        v(vc, m, x0 + nx, y0 + ny, 0, c);
        v(vc, m, x1 + nx, y1 + ny, 0, c);
        v(vc, m, x1 - nx, y1 - ny, 0, c);
        v(vc, m, x0 - nx, y0 - ny, 0, c);
    }

    /** Regular star / polygon: connects vertex i to vertex i+step (n=6, step=2 -> hexagram, n=5, step=2 -> pentagram). */
    public static void starXY(VertexConsumer vc, Matrix4f m, float radius, int n, int step, float width, int c) {
        for (int i = 0; i < n; i++) {
            float a0 = TAU * i / n - TAU / 4f;
            float a1 = TAU * ((i + step) % n) / n - TAU / 4f;
            lineXY(vc, m, radius * Mth.cos(a0), radius * Mth.sin(a0), radius * Mth.cos(a1), radius * Mth.sin(a1), width, c);
        }
    }

    public static void ticksXY(VertexConsumer vc, Matrix4f m, float r0, float r1, int count, float width, int c) {
        for (int i = 0; i < count; i++) {
            float a = TAU * i / count;
            float cs = Mth.cos(a), sn = Mth.sin(a);
            lineXY(vc, m, r0 * cs, r0 * sn, r1 * cs, r1 * sn, width, c);
        }
    }

    /** Clock hand pointing at angleDeg (0 = 12 o'clock, clockwise). */
    public static void handXY(VertexConsumer vc, Matrix4f m, float angleDeg, float len, float width, int c) {
        float a = angleDeg * DEG;
        float x = Mth.sin(a) * len, y = Mth.cos(a) * len;
        lineXY(vc, m, -x * 0.15f, -y * 0.15f, x, y, width, c);
    }

    /** Vertical (Y axis) tapered cylinder without caps. */
    public static void cylinderY(VertexConsumer vc, Matrix4f m, float rBottom, float rTop, float y0, float y1, int segs, int cBottom, int cTop) {
        for (int k = 0; k < segs; k++) {
            float a0 = TAU * k / segs, a1 = TAU * (k + 1) / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            v(vc, m, rBottom * c0, y0, rBottom * s0, cBottom);
            v(vc, m, rTop * c0, y1, rTop * s0, cTop);
            v(vc, m, rTop * c1, y1, rTop * s1, cTop);
            v(vc, m, rBottom * c1, y0, rBottom * s1, cBottom);
        }
    }

    /** Tapered cylinder along the Z axis (beams). */
    public static void cylinderZ(VertexConsumer vc, Matrix4f m, float r0, float r1, float z0, float z1, int segs, int c0, int c1) {
        for (int k = 0; k < segs; k++) {
            float a0 = TAU * k / segs, a1 = TAU * (k + 1) / segs;
            float cs0 = Mth.cos(a0), sn0 = Mth.sin(a0), cs1 = Mth.cos(a1), sn1 = Mth.sin(a1);
            v(vc, m, r0 * cs0, r0 * sn0, z0, c0);
            v(vc, m, r1 * cs0, r1 * sn0, z1, c1);
            v(vc, m, r1 * cs1, r1 * sn1, z1, c1);
            v(vc, m, r0 * cs1, r0 * sn1, z0, c0);
        }
    }

    /** Flat diamond (kite) in the XZ plane pointing along +Z, used for knife blades. */
    public static void diamondXZ(VertexConsumer vc, Matrix4f m, float halfWidth, float zTip, float zShoulder, float zBase, int c) {
        v(vc, m, 0, 0, zTip, c);
        v(vc, m, halfWidth, 0, zShoulder, c);
        v(vc, m, 0, 0, zBase, c);
        v(vc, m, -halfWidth, 0, zShoulder, c);
    }

    public static void diamondYZ(VertexConsumer vc, Matrix4f m, float halfWidth, float zTip, float zShoulder, float zBase, int c) {
        v(vc, m, 0, 0, zTip, c);
        v(vc, m, 0, halfWidth, zShoulder, c);
        v(vc, m, 0, 0, zBase, c);
        v(vc, m, 0, -halfWidth, zShoulder, c);
    }
}
