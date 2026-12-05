package com.animepowers.client.render;

import com.animepowers.AnimePowersMod;
import com.animepowers.entity.AtomicBlastEntity;
import com.animepowers.entity.HollowPurpleEntity;
import com.animepowers.entity.KamehamehaEntity;
import com.animepowers.entity.KnifeEntity;
import com.animepowers.entity.PowerEntity;
import com.animepowers.entity.ShadowSoldierEntity;
import com.animepowers.entity.ShockwaveEntity;
import com.animepowers.entity.TimeClockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import static com.animepowers.client.render.FxShapes.argb;

/** All procedural effect renderers (no textures/models needed except the shadow soldier skin). */
public final class FxRenderers {
    private FxRenderers() {}

    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");

    public abstract static class Base<T extends PowerEntity> extends EntityRenderer<T> {
        protected Base(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return WHITE;
        }

        protected static void orient(PowerEntity e, float pt, PoseStack ps) {
            float yaw = Mth.rotLerp(pt, e.yRotO, e.getYRot());
            float pitch = Mth.rotLerp(pt, e.xRotO, e.getXRot());
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(-pitch));
        }
    }

    // =====================================================================================
    //  I AM ATOMIC
    // =====================================================================================
    public static class Atomic extends Base<AtomicBlastEntity> {
        private static final int VIOLET = 0x9B4DFF, MAGENTA = 0xFF5CF0, PINK = 0xFFB8FF, WHITE_C = 0xFFFFFF;

        public Atomic(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(AtomicBlastEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(FxRenderTypes.GLOW);
            float t = e.tickCount + pt;
            float R = e.getRadius();
            float ct = AtomicBlastEntity.CHARGE;

            // ---------- magic circle on the ground ----------
            float circleFade = t < ct + 25f ? 1f : Mth.clamp(1f - (t - ct - 25f) / 45f, 0f, 1f);
            if (circleFade > 0.001f) {
                float grow = PowerEntity.easeOut(t / 22f);
                float a = circleFade * (0.8f + 0.2f * Mth.sin(t * 0.35f));
                ps.pushPose();
                ps.translate(0, 0.07, 0);
                ps.mulPose(Axis.XP.rotationDegrees(90f));
                ps.scale(grow, grow, grow);

                ps.pushPose();
                ps.mulPose(Axis.ZP.rotationDegrees(t * 1.2f));
                Matrix4f m = ps.last().pose();
                FxShapes.ringXY(vc, m, 6.55f, 7.0f, 72, argb(a * 0.9f, VIOLET), argb(a * 0.9f, VIOLET));
                FxShapes.ringXY(vc, m, 5.55f, 5.7f, 72, argb(a * 0.8f, MAGENTA), argb(a * 0.8f, MAGENTA));
                FxShapes.ticksXY(vc, m, 5.8f, 6.4f, 48, 0.1f, argb(a * 0.8f, PINK));
                ps.popPose();

                ps.pushPose();
                ps.mulPose(Axis.ZP.rotationDegrees(-t * 2.2f));
                m = ps.last().pose();
                FxShapes.starXY(vc, m, 5.3f, 6, 2, 0.14f, argb(a, MAGENTA));
                FxShapes.ringXY(vc, m, 3.3f, 3.45f, 60, argb(a * 0.8f, VIOLET), argb(a * 0.8f, VIOLET));
                FxShapes.starXY(vc, m, 3.3f, 8, 3, 0.1f, argb(a * 0.7f, PINK));
                ps.popPose();

                ps.pushPose();
                ps.mulPose(Axis.ZP.rotationDegrees(t * 4.5f));
                m = ps.last().pose();
                FxShapes.starXY(vc, m, 2.6f, 5, 2, 0.12f, argb(a, WHITE_C));
                FxShapes.ringXY(vc, m, 1.3f, 1.5f, 40, argb(a, PINK), argb(a, PINK));
                ps.popPose();

                m = ps.last().pose();
                FxShapes.discXY(vc, m, 7.4f, 64, argb(a * 0.28f, VIOLET), argb(0f, VIOLET));
                ps.popPose();
            }

            // ---------- rising light pillar ----------
            if (t > 6f && t < ct + 16f) {
                float h = Mth.clamp((t - 6f) * 5f, 0f, 170f);
                float cr = 0.25f + 1.35f * Mth.clamp(t / ct, 0f, 1f);
                float fade = t > ct ? Mth.clamp(1f - (t - ct) / 16f, 0f, 1f) : 1f;
                Matrix4f m = ps.last().pose();
                FxShapes.cylinderY(vc, m, cr * 2.4f, cr * 2.4f, 0, h, 24, argb(0.20f * fade, VIOLET), argb(0.04f * fade, VIOLET));
                FxShapes.cylinderY(vc, m, cr * 1.4f, cr * 1.4f, 0, h, 24, argb(0.35f * fade, MAGENTA), argb(0.08f * fade, MAGENTA));
                FxShapes.cylinderY(vc, m, cr * 0.6f, cr * 0.6f, 0, h, 20, argb(0.85f * fade, WHITE_C), argb(0.20f * fade, PINK));
            }

            // ---------- the blast ----------
            float bt = t - ct;
            if (bt > 0f) {
                float p = PowerEntity.easeOut(bt / 22f);
                float r = R * p;
                float life = 1f - Mth.clamp((bt - 22f) / 120f, 0f, 1f) * 0.9f;
                Matrix4f m = ps.last().pose();

                FxShapes.sphere(vc, m, r * 0.50f, r * 0.50f, r * 0.50f, 14, 22, argb(0.85f * life, WHITE_C));
                FxShapes.sphere(vc, m, r * 0.72f, r * 0.72f, r * 0.72f, 14, 22, argb(0.50f * life, PINK));
                FxShapes.sphere(vc, m, r * 0.90f, r * 0.90f, r * 0.90f, 14, 22, argb(0.38f * life, MAGENTA));
                FxShapes.sphere(vc, m, r, r, r, 14, 22, argb(0.30f * life, VIOLET));
                float domeFade = 1f - Mth.clamp(bt / 40f, 0f, 1f);
                FxShapes.sphere(vc, m, r * 1.2f, r * 1.2f, r * 1.2f, 12, 20, argb(0.10f * domeFade, VIOLET));

                // mushroom stem
                float stemP = PowerEntity.easeOut(bt / 45f);
                float h = R * 2.6f * stemP;
                FxShapes.cylinderY(vc, m, R * 0.5f * p, R * 0.2f * stemP, 0, h, 24, argb(0.35f * life, VIOLET), argb(0.22f * life, MAGENTA));
                FxShapes.cylinderY(vc, m, R * 0.28f * p, R * 0.12f * stemP, 0, h, 20, argb(0.45f * life, PINK), argb(0.30f * life, WHITE_C));

                // mushroom cap
                float capP = PowerEntity.easeOut(bt / 60f);
                if (capP > 0.01f) {
                    ps.pushPose();
                    ps.translate(0, h, 0);
                    Matrix4f cm = ps.last().pose();
                    FxShapes.sphere(vc, cm, R * 0.38f * capP, R * 0.22f * capP, R * 0.38f * capP, 10, 18, argb(0.45f * life, WHITE_C));
                    FxShapes.sphere(vc, cm, R * 0.66f * capP, R * 0.36f * capP, R * 0.66f * capP, 12, 20, argb(0.35f * life, MAGENTA));
                    FxShapes.sphere(vc, cm, R * 0.95f * capP, R * 0.50f * capP, R * 0.95f * capP, 12, 22, argb(0.30f * life, VIOLET));
                    ps.popPose();
                }

                // ground shockwave ring
                if (bt < 70f) {
                    float rr = R * 2.1f * PowerEntity.easeOut(bt / 60f);
                    float w = 1.5f + R * 0.2f;
                    float a = 0.65f * (1f - bt / 70f);
                    ps.pushPose();
                    ps.translate(0, 0.2, 0);
                    ps.mulPose(Axis.XP.rotationDegrees(90f));
                    FxShapes.ringXY(vc, ps.last().pose(), Math.max(0f, rr - w), rr, 96, argb(0f, VIOLET), argb(a, PINK));
                    ps.popPose();
                }
            }
        }
    }

    // =====================================================================================
    //  HOLLOW PURPLE
    // =====================================================================================
    public static class Purple extends Base<HollowPurpleEntity> {
        private static final int RED = 0xFF3030, BLUE = 0x3C80FF, PURPLE = 0xAA44FF, PINK = 0xFFB0FF;

        public Purple(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(HollowPurpleEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(FxRenderTypes.GLOW);
            float t = e.tickCount + pt;
            float charge = HollowPurpleEntity.CHARGE;
            ps.pushPose();
            orient(e, pt, ps);

            if (t < charge) {
                float p = t / charge;
                float ease = p * p * (3f - 2f * p);
                float d = Mth.lerp(ease, 2.6f, 0.3f);
                float ang = t * 0.28f;
                float rad = 0.3f + 0.5f * p;
                float cx = Mth.cos(ang) * d, cy = Mth.sin(ang) * d;
                FxShapes.glowBall(vc, ps, cx, cy, 0, rad, RED, 1f);
                FxShapes.glowBall(vc, ps, -cx, -cy, 0, rad, BLUE, 1f);
                // orbit rings
                ps.pushPose();
                ps.mulPose(Axis.ZP.rotationDegrees(t * 6f));
                Matrix4f m = ps.last().pose();
                FxShapes.ringXY(vc, m, d - 0.04f, d + 0.04f, 48, argb(0.5f * p, PINK), argb(0.5f * p, PINK));
                ps.popPose();
            } else {
                float g = PowerEntity.easeOut((t - charge) / HollowPurpleEntity.MERGE);
                float r = 0.5f + 2.1f * g;
                float flash = Mth.clamp(1f - (t - charge) / 6f, 0f, 1f);
                if (flash > 0f) {
                    FxShapes.glowBall(vc, ps, 0, 0, 0, 3.5f * flash + 1f, 0xFFFFFF, flash);
                }
                // layered purple orb
                ps.pushPose();
                Matrix4f m = ps.last().pose();
                FxShapes.sphere(vc, m, r * 0.45f, r * 0.45f, r * 0.45f, 12, 20, argb(0.95f, 0xFFFFFF));
                FxShapes.sphere(vc, m, r * 0.72f, r * 0.72f, r * 0.72f, 12, 20, argb(0.60f, PINK));
                FxShapes.sphere(vc, m, r, r, r, 14, 22, argb(0.55f, PURPLE));
                FxShapes.sphere(vc, m, r * 1.5f, r * 1.5f, r * 1.5f, 12, 20, argb(0.18f, PURPLE));
                ps.popPose();
                // spinning rings
                for (int i = 0; i < 3; i++) {
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotationDegrees(i * 60f + t * 3f));
                    ps.mulPose(Axis.XP.rotationDegrees(70f + i * 20f));
                    ps.mulPose(Axis.ZP.rotationDegrees(t * (8f + i * 3f)));
                    FxShapes.ringXY(vc, ps.last().pose(), r * 1.6f, r * 1.72f, 48, argb(0.7f * g, PINK), argb(0.7f * g, PURPLE));
                    ps.popPose();
                }
                // trail behind the orb once it flies
                if (t > charge + HollowPurpleEntity.MERGE) {
                    Matrix4f tm = ps.last().pose();
                    FxShapes.cylinderZ(vc, tm, r * 0.9f, r * 0.15f, 0f, -16f, 20, argb(0.40f, PURPLE), argb(0f, PURPLE));
                    FxShapes.cylinderZ(vc, tm, r * 0.45f, r * 0.05f, 0f, -16f, 16, argb(0.60f, PINK), argb(0f, PINK));
                }
            }
            ps.popPose();
        }
    }

    // =====================================================================================
    //  KAMEHAMEHA
    // =====================================================================================
    public static class Kame extends Base<KamehamehaEntity> {
        private static final int BLUE = 0x2FA8FF, CYAN = 0x9BF3FF;

        public Kame(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(KamehamehaEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(FxRenderTypes.GLOW);
            float t = e.tickCount + pt;
            float ch = KamehamehaEntity.CHARGE;
            ps.pushPose();
            orient(e, pt, ps);

            if (t < ch) {
                float p = t / ch;
                float r = 0.12f + 0.9f * p;
                FxShapes.glowBall(vc, ps, 0, 0, 0, r, BLUE, 1f);
                for (int i = 0; i < 3; i++) {
                    float f = (t * 0.045f + i / 3f) % 1f;
                    float rr = r + (1f - f) * 2.4f;
                    FxShapes.ringXY(vc, ps.last().pose(), rr - 0.05f, rr, 36, argb(f * 0.7f * p, CYAN), argb(f * 0.7f * p, CYAN));
                }
            } else {
                float ft = t - ch;
                float grow = PowerEntity.easeOut(ft / 3f);
                float fade = Mth.clamp((KamehamehaEntity.FIRE - ft) / 8f, 0f, 1f);
                float s = grow * fade;
                if (s > 0.001f) {
                    float len = Math.max(e.getBeamLength(), 1f);
                    float pulse = 1f + 0.1f * Mth.sin(t * 1.9f);
                    float r = 1.2f * s * pulse;
                    Matrix4f m = ps.last().pose();
                    FxShapes.cylinderZ(vc, m, r * 1.5f, r * 1.7f, 0, len, 28, argb(0.18f, BLUE), argb(0.18f, BLUE));
                    FxShapes.cylinderZ(vc, m, r, r * 1.05f, 0, len, 28, argb(0.40f, BLUE), argb(0.40f, BLUE));
                    FxShapes.cylinderZ(vc, m, r * 0.62f, r * 0.64f, 0, len, 24, argb(0.65f, CYAN), argb(0.65f, CYAN));
                    FxShapes.cylinderZ(vc, m, r * 0.30f, r * 0.31f, 0, len, 20, argb(0.95f, 0xFFFFFF), argb(0.95f, 0xFFFFFF));

                    // energy rings travelling along the beam
                    int count = Math.max(1, (int) (len / 4f));
                    for (int k = 0; k < count; k++) {
                        float z = (ft * 2.4f + k * 4f) % len;
                        ps.pushPose();
                        ps.translate(0, 0, z);
                        float a = 0.7f * (1f - z / len) * s;
                        FxShapes.ringXY(vc, ps.last().pose(), r * 1.5f, r * 1.7f, 28, argb(a, CYAN), argb(a, CYAN));
                        ps.popPose();
                    }
                    // origin and impact orbs
                    FxShapes.glowBall(vc, ps, 0, 0, 0.3f, 1.3f * s * pulse, BLUE, 1f);
                    FxShapes.glowBall(vc, ps, 0, 0, len, 2.1f * s * pulse, CYAN, 1f);
                }
            }
            ps.popPose();
        }
    }

    // =====================================================================================
    //  SERIOUS PUNCH
    // =====================================================================================
    public static class Shock extends Base<ShockwaveEntity> {
        private static final int ORANGE = 0xFF8A3C, WHITE_C = 0xFFFFFF;

        public Shock(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(ShockwaveEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(FxRenderTypes.GLOW);
            float t = e.tickCount + pt;
            float wind = ShockwaveEntity.WINDUP;
            ps.pushPose();
            orient(e, pt, ps);

            if (t < wind) {
                float p = t / wind;
                FxShapes.glowBall(vc, ps, 0, 0, 0.3f, 0.12f + 0.55f * p, ORANGE, 1f);
            } else {
                float bt = t - wind;
                float max = ShockwaveEntity.MAX_RANGE;
                float range = Math.min(max, bt * ShockwaveEntity.SPEED);
                float fade = 1f - Mth.clamp(bt / 36f, 0f, 1f);

                if (bt < 10f) {
                    float k = 1f - bt / 10f;
                    FxShapes.glowBall(vc, ps, 0, 0, 0, 0.8f + 3.2f * k, WHITE_C, k);
                }
                Matrix4f m = ps.last().pose();
                if (fade > 0f) {
                    FxShapes.cylinderZ(vc, m, 0.4f, 1.5f + range * 0.3f, 0f, range, 32, argb(0.28f * fade, WHITE_C), argb(0.03f * fade, ORANGE));
                }
                for (int k = 0; k < 8; k++) {
                    float d = bt * ShockwaveEntity.SPEED - k * 3.2f;
                    if (d <= 0f || d > max) continue;
                    float a = 0.8f * (1f - d / max);
                    float rr = 1.2f + d * 0.3f;
                    ps.pushPose();
                    ps.translate(0, 0, d);
                    FxShapes.ringXY(vc, ps.last().pose(), rr - 0.6f, rr, 40, argb(a * 0.25f, ORANGE), argb(a, WHITE_C));
                    ps.popPose();
                }
            }
            ps.popPose();
        }
    }

    // =====================================================================================
    //  TIME STOP CLOCK (The World = gold, Sakuya = silver-blue)
    // =====================================================================================
    public static class Clock extends Base<TimeClockEntity> {
        public Clock(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(TimeClockEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            VertexConsumer vc = buf.getBuffer(FxRenderTypes.GLOW);
            float t = e.tickCount + pt;
            int style = e.getStyle();
            float dur = e.getDuration();
            int c1 = style == 0 ? 0xFFC83A : 0x58B4FF;
            int c2 = style == 0 ? 0xFFF1B0 : 0xE0F4FF;

            // expanding bubble + ground ripple
            if (t < 20f) {
                float p = PowerEntity.easeOut(t / 14f);
                float r = e.getRadius() * p;
                float a = 1f - Mth.clamp(t / 20f, 0f, 1f);
                Matrix4f m = ps.last().pose();
                FxShapes.sphere(vc, m, r, r, r, 18, 32, argb(0.28f * a, c1));
                ps.pushPose();
                ps.translate(0, 0.15, 0);
                ps.mulPose(Axis.XP.rotationDegrees(90f));
                FxShapes.ringXY(vc, ps.last().pose(), Math.max(0f, r - 2.5f), r, 96, argb(0f, c1), argb(0.8f * a, c2));
                ps.popPose();
            }

            // ground magic ring under the caster
            float fadeIn = Mth.clamp(t / 10f, 0f, 1f);
            float fadeOut = Mth.clamp((dur - t) / 12f, 0f, 1f);
            float a = fadeIn * fadeOut;
            if (a <= 0.001f) return;
            ps.pushPose();
            ps.translate(0, 0.08, 0);
            ps.mulPose(Axis.XP.rotationDegrees(90f));
            ps.mulPose(Axis.ZP.rotationDegrees(t * (style == 0 ? 2f : -3f)));
            Matrix4f gm = ps.last().pose();
            FxShapes.ringXY(vc, gm, 3.5f, 3.7f, 64, argb(a * 0.8f, c1), argb(a * 0.8f, c1));
            FxShapes.starXY(vc, gm, 3.4f, style == 0 ? 12 : 6, style == 0 ? 5 : 2, 0.08f, argb(a * 0.8f, c2));
            ps.popPose();

            // the big clock hanging in the sky in front of the caster
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(pt, e.yRotO, e.getYRot())));
            ps.translate(0, 9, 12);
            float pulse = 1f + 0.03f * Mth.sin(t * 0.5f);
            ps.scale(pulse, pulse, pulse);
            Matrix4f m = ps.last().pose();
            FxShapes.discXY(vc, m, 6.3f, 64, argb(a * 0.10f, c1), argb(a * 0.02f, c1));
            FxShapes.ringXY(vc, m, 5.7f, 6.0f, 72, argb(a * 0.9f, c1), argb(a * 0.9f, c1));
            FxShapes.ringXY(vc, m, 5.05f, 5.15f, 72, argb(a * 0.6f, c2), argb(a * 0.6f, c2));
            FxShapes.ticksXY(vc, m, 4.3f, 5.0f, 12, 0.22f, argb(a, c2));
            FxShapes.ticksXY(vc, m, 4.7f, 5.0f, 60, 0.06f, argb(a * 0.7f, c1));

            float minute, hour;
            if (style == 0) {
                float spin = PowerEntity.easeOut(t / 26f);
                minute = 360f * 12f * spin;
                hour = 360f * spin;
            } else {
                float tick = (float) Math.floor(t / 10f) + PowerEntity.easeOut((t % 10f) / 3f);
                minute = -tick * 6f;
                hour = -tick * 0.5f;
            }
            FxShapes.handXY(vc, m, hour, 3.0f, 0.34f, argb(a, c2));
            FxShapes.handXY(vc, m, minute, 4.6f, 0.22f, argb(a, 0xFFFFFF));
            FxShapes.discXY(vc, m, 0.45f, 20, argb(a, 0xFFFFFF), argb(a, c1));
            ps.popPose();
        }
    }

    // =====================================================================================
    //  SAKUYA KNIFE
    // =====================================================================================
    public static class Knife extends EntityRenderer<KnifeEntity> {
        public Knife(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public boolean shouldRender(KnifeEntity entity, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public ResourceLocation getTextureLocation(KnifeEntity entity) {
            return WHITE;
        }

        @Override
        public void render(KnifeEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            float t = e.tickCount + pt;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(pt, e.yRotO, e.getYRot())));
            ps.mulPose(Axis.XP.rotationDegrees(-Mth.rotLerp(pt, e.xRotO, e.getXRot())));
            if (!e.isFlying()) {
                ps.translate(0, Mth.sin(t * 0.2f + e.getId()) * 0.03f, 0);
            }
            ps.scale(1.6f, 1.6f, 1.6f);

            VertexConsumer solid = buf.getBuffer(FxRenderTypes.SOLID);
            Matrix4f m = ps.last().pose();
            int blade = 0xFFDCE6F2;
            int edge = 0xFFB8C8DC;
            FxShapes.diamondXZ(solid, m, 0.07f, 0.55f, 0.10f, -0.18f, blade);
            FxShapes.diamondYZ(solid, m, 0.07f, 0.55f, 0.10f, -0.18f, edge);
            FxShapes.cylinderZ(solid, m, 0.03f, 0.03f, -0.46f, -0.18f, 6, 0xFF5A3A28, 0xFF5A3A28);

            VertexConsumer glow = buf.getBuffer(FxRenderTypes.GLOW);
            FxShapes.glowBall(glow, ps, 0, 0, 0.1f, 0.12f, 0x9CC8FF, e.isFlying() ? 0.9f : 0.5f);
            if (e.isFlying()) {
                Matrix4f gm = ps.last().pose();
                FxShapes.cylinderZ(glow, gm, 0.05f, 0.0f, -0.2f, -3.2f, 8, argb(0.5f, 0x9CC8FF), argb(0f, 0x9CC8FF));
            }
            ps.popPose();
        }
    }

    // =====================================================================================
    //  SHADOW SOLDIER
    // =====================================================================================
    public static class Shadow extends HumanoidMobRenderer<ShadowSoldierEntity, HumanoidModel<ShadowSoldierEntity>> {
        private static final ResourceLocation TEX = new ResourceLocation(AnimePowersMod.MODID, "textures/entity/shadow_soldier.png");

        public Shadow(EntityRendererProvider.Context ctx) {
            super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
        }

        @Override
        public ResourceLocation getTextureLocation(ShadowSoldierEntity entity) {
            return TEX;
        }

        @Override
        protected RenderType getRenderType(ShadowSoldierEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
            return RenderType.entityTranslucent(TEX);
        }
    }
}
