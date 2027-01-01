package com.tico.emotes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/** Desenha o céu com quadrados coloridos numa esfera ao redor da câmera. */
public final class SkyRenderer {
    private static final float R = 100f;
    private static BufferBuilder buffer;
    private static Matrix4f matrix;

    public static void render(MatrixStack matrices, Sky sky) {
        float t = (Util.getMeasuringTimeMs() % 3_600_000L) / 1000f;
        matrix = matrices.peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        dome(sky);
        stars(sky, t);
        effects(sky, t);

        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static Vector3f dir(float azimuth, float elevation) {
        float a = (float) Math.toRadians(azimuth), e = (float) Math.toRadians(elevation);
        return new Vector3f((float) (Math.cos(e) * Math.sin(a)), (float) Math.sin(e), (float) (-Math.cos(e) * Math.cos(a)));
    }

    private static void v(Vector3f d, int rgb, float alpha) {
        buffer.vertex(matrix, d.x * R, d.y * R, d.z * R)
                .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f,
                        Math.max(0f, Math.min(1f, alpha)))
                .next();
    }

    /** Faixa entre duas elevações, com cor e transparência em cada borda. */
    private static void band(float az0, float az1, float el0, float el1, int c0, float a0, int c1, float a1) {
        v(dir(az0, el0), c0, a0);
        v(dir(az1, el0), c0, a0);
        v(dir(az1, el1), c1, a1);
        v(dir(az0, el1), c1, a1);
    }

    private static void dome(Sky s) {
        for (int az = 0; az < 360; az += 15) {
            band(az, az + 15, -90, 0, s.bottom, 1, s.horizon, 1);
            band(az, az + 15, 0, 30, s.horizon, 1, mix(s.horizon, s.top, .7f), 1);
            band(az, az + 15, 30, 90, mix(s.horizon, s.top, .7f), 1, s.top, 1);
        }
    }

    private static int mix(int a, int b, float f) {
        int r = (int) ((a >> 16 & 255) * (1 - f) + (b >> 16 & 255) * f);
        int g = (int) ((a >> 8 & 255) * (1 - f) + (b >> 8 & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }

    /** Disco (ou anel) no céu. size = raio aproximado; inner/outer = transparência no centro e na borda. */
    private static void disc(Vector3f center, float hole, float size, float squash, float tilt, int c0, float a0, int c1, float a1) {
        Vector3f d = new Vector3f(center).normalize();
        Vector3f right = new Vector3f(d).cross(0, 1, 0).normalize();
        Vector3f up = new Vector3f(right).cross(d).normalize();
        right.rotateAxis(tilt, d.x, d.y, d.z);
        up.rotateAxis(tilt, d.x, d.y, d.z);
        int n = 24;
        for (int i = 0; i < n; i++) {
            float p = (float) (i * Math.PI * 2 / n), q = (float) ((i + 1) * Math.PI * 2 / n);
            v(edge(d, right, up, p, hole, squash), c0, a0);
            v(edge(d, right, up, p, size, squash), c1, a1);
            v(edge(d, right, up, q, size, squash), c1, a1);
            v(edge(d, right, up, q, hole, squash), c0, a0);
        }
    }

    private static Vector3f edge(Vector3f d, Vector3f right, Vector3f up, float angle, float radius, float squash) {
        float x = (float) Math.cos(angle) * radius / R, y = (float) Math.sin(angle) * radius * squash / R;
        return new Vector3f(d).add(right.x * x + up.x * y, right.y * x + up.y * y, right.z * x + up.z * y);
    }

    /** Lua ou planeta cheio, com brilho em volta. */
    private static void orb(Vector3f d, float size, int color, int glow) {
        disc(d, size, size * 2.2f, 1, 0, glow, .55f, glow, 0);
        disc(d, 0, size, 1, 0, color, 1, color, 1);
    }

    /** Risco entre dois pontos, sumindo na cauda. */
    private static void streak(Vector3f head, Vector3f tail, float width, int color, float alpha) {
        Vector3f side = new Vector3f(head).sub(tail).cross(head).normalize().mul(width / R);
        v(new Vector3f(head).add(side), color, alpha);
        v(new Vector3f(head).sub(side), color, alpha);
        v(new Vector3f(tail), color, 0);
        v(new Vector3f(tail), color, 0);
    }

    private static void stars(Sky s, float t) {
        Random r = new Random(42);
        for (int i = 0; i < s.stars; i++) {
            float az = r.nextFloat() * 360;
            float el = (float) Math.toDegrees(Math.asin(r.nextFloat() * 1.1f - .1f));
            float size = .08f + r.nextFloat() * r.nextFloat() * .3f;
            float twinkle = .65f + .35f * (float) Math.sin(t * (1 + r.nextFloat() * 3) + i);
            disc4(dir(az, el), size, 0xFFFFFF, twinkle);
        }
    }

    private static void disc4(Vector3f d, float size, int color, float alpha) {
        Vector3f right = new Vector3f(d).cross(0, 1, 0).normalize().mul(size / R);
        Vector3f up = new Vector3f(right).cross(d).normalize().mul(size / R);
        v(new Vector3f(d).add(right), color, alpha);
        v(new Vector3f(d).add(up), color, alpha);
        v(new Vector3f(d).sub(right), color, alpha);
        v(new Vector3f(d).sub(up), color, alpha);
    }

    private static void effects(Sky s, float t) {
        Random r = new Random(7);
        switch (s.fx) {
            case NONE -> { }
            case AURORA -> aurora(t, 0x32FF9A, 0x3A7BFF);
            case AURORA_PINK -> aurora(t, 0xFF4FC3, 0x8A3BFF);
            case RED_MOON -> orb(dir(0, 45), 14, 0xC4140C, 0xFF2010);
            case BLACK_MOON -> {
                orb(dir(0, 50), 13, 0x000000, 0xFF9A50);
                disc(dir(0, 50), 13, 14, 1, 0, 0xFFE0B0, 1, 0xFF8030, .6f);
            }
            case BLUE_MOON -> {
                orb(dir(20, 35), 26, 0xA8D4FF, 0x3C86FF);
                for (int i = 0; i < 9; i++) {
                    disc(dir(12 + r.nextFloat() * 16, 28 + r.nextFloat() * 14), 0, 2 + r.nextFloat() * 3, 1, 0,
                            0x7FAEE0, .8f, 0x7FAEE0, .3f);
                }
            }
            case METEORS -> {
                for (int i = 0; i < 45; i++) {
                    float phase = (t * (.35f + r.nextFloat() * .5f) + r.nextFloat()) % 1f;
                    float az = r.nextFloat() * 360, el = 35 + r.nextFloat() * 50;
                    Vector3f head = dir(az + phase * 30, el - phase * 35);
                    Vector3f tail = dir(az + phase * 30 - 7, el - phase * 35 + 8);
                    streak(head, tail, .45f, i % 3 == 0 ? 0xFFB060 : 0xE8F4FF, (float) Math.sin(phase * Math.PI));
                }
            }
            case GALAXY -> {
                for (int i = 0; i < 160; i++) {
                    float az = i * 2.25f, el = 55 * (float) Math.sin(Math.toRadians(az)) + (float) r.nextGaussian() * 6;
                    int color = i % 3 == 0 ? 0x8A6CFF : i % 3 == 1 ? 0x4A8CFF : 0xFFD9B0;
                    disc(dir(az, el), 0, 5 + r.nextFloat() * 8, .7f, 0, color, .14f, color, 0);
                }
                for (int i = 0; i < 1200; i++) {
                    float az = r.nextFloat() * 360;
                    float el = 55 * (float) Math.sin(Math.toRadians(az)) + (float) r.nextGaussian() * 7;
                    disc4(dir(az, el), .12f, 0xFFF4E0, .8f);
                }
            }
            case NEBULA -> {
                int[] colors = {0xB030FF, 0xFF3CA0, 0x3060FF};
                for (int i = 0; i < 60; i++) {
                    int color = colors[i % 3];
                    disc(dir(r.nextFloat() * 360, 5 + r.nextFloat() * 75), 0, 10 + r.nextFloat() * 22, .6f,
                            r.nextFloat() * 3, color, .22f, color, 0);
                }
            }
            case SUNSET -> {
                orb(dir(270, 7), 12, 0xFFE9A0, 0xFF8A30);
                for (int i = 0; i < 28; i++) {
                    disc(dir(r.nextFloat() * 360 + t * .4f, 8 + r.nextFloat() * 28), 0, 10 + r.nextFloat() * 14, .18f,
                            0, 0xFF9C80, .55f, 0xB04A70, 0);
                }
            }
            case SYNTH -> {
                orb(dir(0, 14), 22, 0xFFB03A, 0xFF2D95);
                // Listras escuras no sol.
                for (int i = 0; i < 6; i++) band(-15, 15, 3 + i * 3.4f, 3.6f + i * 3.4f + (5 - i) * .25f,
                        0x2A0840, 1, 0x2A0840, 1);
                for (int az = 0; az < 360; az += 10) band(az, az + .5f, -40, 0, 0x20E8FF, 0, 0x20E8FF, .9f);
                for (int i = 0; i < 8; i++) {
                    float el = -40f * ((i + t * .5f) % 8) / 8f;
                    for (int az = 0; az < 360; az += 15) band(az, az + 15, el - .3f, el, 0x20E8FF, .7f, 0x20E8FF, .7f);
                }
            }
            case BLACK_HOLE -> {
                Vector3f d = dir(0, 48);
                disc(d, 12, 40, .28f, .3f + .03f * (float) Math.sin(t), 0xFFD080, .95f, 0xFF4000, 0);
                disc(d, 0, 14, 1, 0, 0x000000, 1, 0x000000, 1);
                disc(d, 14, 17, 1, 0, 0xFFF0C0, 1, 0xFF7010, 0);
                for (int i = 0; i < 80; i++) {
                    float a = r.nextFloat() * 6.283f + t * (.4f + r.nextFloat() * .5f), rad = 18 + r.nextFloat() * 20;
                    disc4(dir((float) Math.cos(a) * rad, 48 + (float) Math.sin(a) * rad * .3f), .35f, 0xFFB050, .9f);
                }
            }
            case PLANET -> {
                Vector3f d = dir(-25, 40);
                orb(d, 18, 0xC98A55, 0x805030);
                disc(d, 6, 10, .9f, 0, 0xE0AE78, .7f, 0xA86A40, .7f);
                disc(d, 23, 34, .25f, .45f, 0xE8D8B0, .9f, 0x9A8060, .3f);
                orb(dir(60, 62), 4, 0xC8C8D0, 0x606070);
            }
            case MATRIX -> {
                for (int i = 0; i < 260; i++) {
                    float az = r.nextFloat() * 360, speed = 12 + r.nextFloat() * 28;
                    float head = 90 - (t * speed + r.nextFloat() * 130) % 130;
                    for (int k = 0; k < 9; k++) {
                        disc4(dir(az, head + k * 2.2f), .55f, k == 0 ? 0xD0FFD0 : 0x20E040, 1 - k / 9f);
                    }
                }
            }
            case STORM -> {
                for (int i = 0; i < 90; i++) {
                    disc(dir(r.nextFloat() * 360 + t * 1.5f, 5 + r.nextFloat() * 80), 0, 14 + r.nextFloat() * 20, .45f,
                            0, 0x0A0B10, .55f, 0x0A0B10, 0);
                }
                if (t % 4f < .15f || (t % 7f > .3f && t % 7f < .4f)) {
                    Random bolt = new Random((long) (t / 4f) * 31 + 5);
                    float az = bolt.nextFloat() * 360, el = 60;
                    while (el > 2) {
                        float nextAz = az + (bolt.nextFloat() - .5f) * 14, nextEl = el - 4 - bolt.nextFloat() * 6;
                        streak(dir(az, el), dir(nextAz, nextEl), .5f, 0xFFFFFF, 1);
                        streak(dir(nextAz, nextEl), dir(az, el), .5f, 0xFFFFFF, 1);
                        az = nextAz;
                        el = nextEl;
                    }
                    disc(dir(az, 35), 0, 60, 1, 0, 0xB0C0FF, .35f, 0xB0C0FF, 0);
                }
            }
            case RAINBOW -> {
                int[] colors = {0x8A2BE2, 0x3A50FF, 0x20B0FF, 0x30D050, 0xFFE030, 0xFF8A20, 0xFF3030};
                for (int i = 0; i < colors.length; i++) {
                    disc(dir(0, -5), 50 + i * 3, 53 + i * 3, 1, 0, colors[i], .7f, colors[i], .7f);
                }
                orb(dir(180, 55), 9, 0xFFFBE0, 0xFFE070);
            }
            case FIREWORKS -> {
                int[] colors = {0xFF4040, 0x40FF60, 0x40A0FF, 0xFFE040, 0xFF50E0, 0xFFFFFF};
                for (int i = 0; i < 10; i++) {
                    float cycle = t / 2.2f + i * .37f;
                    float phase = cycle % 1f;
                    Random shot = new Random((long) cycle * 97 + i);
                    float az = shot.nextFloat() * 360, el = 20 + shot.nextFloat() * 50;
                    int color = colors[shot.nextInt(colors.length)];
                    for (int k = 0; k < 40; k++) {
                        float a = k * .157f * 7, len = (6 + shot.nextFloat() * 8) * (float) Math.sqrt(phase);
                        float x = (float) Math.cos(a) * len, y = (float) Math.sin(a) * len - 6 * phase * phase;
                        disc4(dir(az + x, el + y), .5f, color, 1 - phase);
                    }
                }
            }
            case COMET -> {
                float az = -30 + 8 * (float) Math.sin(t * .03f);
                Vector3f head = dir(az, 42);
                for (int i = -3; i <= 3; i++) streak(head, dir(az - 45 - i * 2, 62 + i * 3), 1.6f, 0x80D8FF, .55f);
                orb(head, 3, 0xFFFFFF, 0x70C8FF);
            }
            case EMBERS -> {
                for (int i = 0; i < 40; i++) {
                    disc(dir(r.nextFloat() * 360 + t * 2, 10 + r.nextFloat() * 70), 0, 12 + r.nextFloat() * 18, .4f,
                            0, 0x100000, .6f, 0x100000, 0);
                }
                for (int i = 0; i < 350; i++) {
                    float el = -10 + (r.nextFloat() * 90 + t * (4 + r.nextFloat() * 8)) % 90;
                    disc4(dir(r.nextFloat() * 360, el), .25f, i % 2 == 0 ? 0xFF8020 : 0xFFD040, 1 - (el + 10) / 90f);
                }
            }
        }
    }

    private static void aurora(float t, int low, int high) {
        for (int layer = 0; layer < 3; layer++) {
            for (int az = 0; az < 360; az += 3) {
                float e0 = wave(az, t, layer), e1 = wave(az + 3, t, layer);
                float a = .25f + .3f * (float) Math.max(0, Math.sin(Math.toRadians(az * 5 + layer * 90) + t * .7f));
                v(dir(az, e0), low, a);
                v(dir(az + 3, e1), low, a);
                v(dir(az + 3, e1 + 22), high, 0);
                v(dir(az, e0 + 22), high, 0);
                v(dir(az, e0 - 3), low, 0);
                v(dir(az + 3, e1 - 3), low, 0);
                v(dir(az + 3, e1), low, a);
                v(dir(az, e0), low, a);
            }
        }
    }

    private static float wave(float az, float t, int layer) {
        double a = Math.toRadians(az);
        return (float) (18 + layer * 15 + 7 * Math.sin(a * 3 + t * .25 + layer * 2) + 3 * Math.sin(a * 8 - t * .4));
    }
}
