package com.tico.emotes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Trails desenhados com fitas e formas próprias, sem partículas. */
public final class TrailRenderer {
    private record Point(Vec3d pos, long time) {}

    private static final Deque<Point> POINTS = new ArrayDeque<>();
    private static Object world;
    private static BufferBuilder buffer;
    private static Matrix4f matrix;
    private static Vec3d camera;

    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(TrailRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        int type = EmoteConfig.get().trail;
        if (client.player == null || type <= 0 || type >= Pvp.TRAILS.length || client.player.isInvisible()
                || client.player.isSpectator()) {
            POINTS.clear();
            return;
        }
        if (world != client.world) {
            POINTS.clear();
            world = client.world;
        }
        TrailStyle style = TrailStyle.of(type);
        long now = System.currentTimeMillis();
        long life = (long) (style.length * 1000);
        Vec3d pos = client.player.getLerpedPos(context.tickDelta());
        Point last = POINTS.peekFirst();
        if (last != null && last.pos().squaredDistanceTo(pos) > 25) POINTS.clear(); // teleporte
        last = POINTS.peekFirst();
        if (last == null || last.pos().squaredDistanceTo(pos) > 0.01) POINTS.addFirst(new Point(pos, now));
        POINTS.removeIf(p -> now - p.time() > life);
        while (POINTS.size() > 160) POINTS.removeLast();
        if (POINTS.size() < 2) return;

        List<Point> points = new ArrayList<>(POINTS);
        camera = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        matrix = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        if (type == 7) RenderSystem.defaultBlendFunc(); // sombra escurece
        else RenderSystem.blendFunc(770, 1);            // os outros brilham
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        float time = (now % 100_000) / 1000f * style.speed;
        for (int i = 0; i < points.size() - 1; i++) {
            segment(type, style, points, i, time, (float) (now - points.get(i).time()) / life,
                    (float) (now - points.get(i + 1).time()) / life);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int color(int type, TrailStyle s, float age, float time) {
        if (type == 12) return java.awt.Color.HSBtoRGB(age - time * .3f, .85f, 1f) & 0xFFFFFF;
        float saturation = type == 2 ? .35f : .85f, value = type == 7 ? .18f : 1f;
        int a = java.awt.Color.HSBtoRGB(s.hue1, saturation, value);
        int b = java.awt.Color.HSBtoRGB(s.hue2, saturation, value);
        float f = type == 8 ? .5f + .5f * MathHelper.sin(age * 8 - time * 4) : Math.min(1, age);
        int r = (int) MathHelper.lerp(f, a >> 16 & 255, b >> 16 & 255);
        int g = (int) MathHelper.lerp(f, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) MathHelper.lerp(f, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    private static void segment(int type, TrailStyle s, List<Point> points, int i, float time, float age0, float age1) {
        Vec3d p0 = points.get(i).pos(), p1 = points.get(i + 1).pos();
        float a0 = s.alpha * Math.max(0, 1 - age0), a1 = s.alpha * Math.max(0, 1 - age1);
        int c0 = color(type, s, age0, time), c1 = color(type, s, age1, time);
        double w = s.width;
        switch (type) {
            case 2 -> { // luz: duas fitas, uma larga e fraca e um núcleo fino
                ribbon(p0, p1, .9, w, w, c0, a0 * .35f, c1, a1 * .35f);
                ribbon(p0, p1, .9, w * .25, w * .25, 0xFFFFFF, a0, 0xFFFFFF, a1);
            }
            case 3 -> { // fogo: línguas que ondulam
                for (int k = 0; k < 3; k++) {
                    double h0 = w * (1 + .6 * MathHelper.sin(time * 9 + i * .9f + k * 2)) * (1 - age0);
                    double h1 = w * (1 + .6 * MathHelper.sin(time * 9 + (i + 1) * .9f + k * 2)) * (1 - age1);
                    ribbon(p0, p1, .15 + k * .25, h0, h1, c0, a0 * .7f, c1, a1 * .7f);
                }
            }
            case 4 -> { // elétrico: raios quebrados que mudam de forma
                for (int k = 0; k < 3; k++) {
                    Vec3d q0 = p0.add(jitter(i, k, time, w)), q1 = p1.add(jitter(i + 1, k, time, w));
                    ribbon(q0, q1, .3 + k * .5, .045, .045, k == 0 ? 0xFFFFFF : c0, a0, k == 0 ? 0xFFFFFF : c1, a1);
                }
            }
            case 5, 10 -> { // estrelas e formas geométricas girando
                if (i % 3 != 0) return;
                Vec3d center = p0.add(jitter(i / 3, 1, 0, w)).add(0, .7, 0);
                shape(center, w * .35 * (1 - age0 * .6), type == 5 ? 10 : 3 + (i / 3) % 3, type == 5 ? .4 : 1,
                        time * 2 + i, c0, a0);
            }
            case 6 -> { // mágico: duas hélices
                for (int k = 0; k < 2; k++) {
                    Vec3d q0 = p0.add(helix(i, k, time, w)), q1 = p1.add(helix(i + 1, k, time, w));
                    ribbon(q0, q1, .8, .09, .09, k == 0 ? c0 : c1, a0, k == 0 ? c0 : c1, a1);
                }
            }
            case 9 -> { // linhas luminosas
                for (int k = 0; k < 5; k++) ribbon(p0, p1, .15 + k * .38, .03, .03, c0, a0, c1, a1);
            }
            case 11 -> { // fita 3D: tubo de quatro faces que torce
                for (int k = 0; k < 4; k++) {
                    Vec3d o0 = ring(p0, p1, time * 3 + i * .25f, k, w * .35 * (1 - age0));
                    Vec3d o1 = ring(p0, p1, time * 3 + i * .25f, k + 1, w * .35 * (1 - age0));
                    Vec3d o2 = ring(p0, p1, time * 3 + (i + 1) * .25f, k + 1, w * .35 * (1 - age1));
                    Vec3d o3 = ring(p0, p1, time * 3 + (i + 1) * .25f, k, w * .35 * (1 - age1));
                    float shade = k % 2 == 0 ? 1f : .55f;
                    v(o0.add(0, .8, 0), c0, a0 * shade);
                    v(o1.add(0, .8, 0), c0, a0 * shade);
                    v(o2.add(p1.subtract(p0)).add(0, .8, 0), c1, a1 * shade);
                    v(o3.add(p1.subtract(p0)).add(0, .8, 0), c1, a1 * shade);
                }
            }
            default -> { // energia, sombra, gradiente e arco-íris: fita vertical ondulante
                double wave0 = .12 * MathHelper.sin(time * 6 - i * .5f), wave1 = .12 * MathHelper.sin(time * 6 - (i + 1) * .5f);
                double h0 = w * 1.5 * (1 - age0 * .7), h1 = w * 1.5 * (1 - age1 * .7);
                ribbon(p0.add(0, wave0, 0), p1.add(0, wave1, 0), .4, h0, h1, c0, a0, c1, a1);
                if (type == 1) ribbon(p0.add(0, wave0, 0), p1.add(0, wave1, 0), .4 + h0 / 2, .05, .05, 0xFFFFFF, a0, 0xFFFFFF, a1);
            }
        }
    }

    private static void ribbon(Vec3d p0, Vec3d p1, double base, double h0, double h1, int c0, float a0, int c1, float a1) {
        v(p0.add(0, base, 0), c0, a0);
        v(p1.add(0, base, 0), c1, a1);
        v(p1.add(0, base + h1, 0), c1, a1);
        v(p0.add(0, base + h0, 0), c0, a0);
    }

    private static Vec3d jitter(int i, int k, float time, double w) {
        java.util.Random r = new java.util.Random(i * 31L + k * 977L + (long) (time * 12));
        return new Vec3d((r.nextDouble() - .5) * w, (r.nextDouble() - .5) * w * 1.5, (r.nextDouble() - .5) * w);
    }

    private static Vec3d helix(int i, int k, float time, double w) {
        double a = i * .45 - time * 5 + k * Math.PI;
        return new Vec3d(Math.cos(a) * w * .6, Math.sin(a) * w * .6, Math.sin(a + 1.2) * w * .3);
    }

    private static Vec3d ring(Vec3d p0, Vec3d p1, float twist, int k, double radius) {
        Vec3d dir = p1.subtract(p0).normalize();
        Vec3d side = dir.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = side.crossProduct(dir).normalize();
        double a = twist + k * Math.PI / 2;
        return p0.add(side.multiply(Math.cos(a) * radius)).add(up.multiply(Math.sin(a) * radius));
    }

    /** Estrela (inner < 1) ou polígono, sempre virado para a câmera. */
    private static void shape(Vec3d center, double radius, int corners, double inner, double spin, int color, float alpha) {
        Vec3d look = camera.subtract(center).normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(look).normalize();
        for (int k = 0; k < corners; k++) {
            double a = spin + k * Math.PI * 2 / corners, b = spin + (k + 1) * Math.PI * 2 / corners;
            double ra = k % 2 == 0 ? radius : radius * inner, rb = k % 2 == 0 ? radius * inner : radius;
            Vec3d e0 = center.add(right.multiply(Math.cos(a) * ra)).add(up.multiply(Math.sin(a) * ra));
            Vec3d e1 = center.add(right.multiply(Math.cos(b) * rb)).add(up.multiply(Math.sin(b) * rb));
            v(center, 0xFFFFFF, alpha);
            v(e0, color, alpha);
            v(e1, color, alpha);
            v(center, 0xFFFFFF, alpha);
        }
    }

    private static void v(Vec3d p, int c, float alpha) {
        buffer.vertex(matrix, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z))
                .color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f,
                        Math.max(0f, Math.min(1f, alpha)))
                .next();
    }

    /** Exemplo animado dentro do menu: o mesmo desenho, com um caminho em forma de oito. */
    public static void preview(net.minecraft.client.gui.DrawContext ctx, int type, int cx, int cy, int size) {
        if (type <= 0 || type >= Pvp.TRAILS.length) return;
        TrailStyle style = TrailStyle.of(type);
        float now = (System.currentTimeMillis() % 100_000) / 1000f;
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < 28; i++) {
            double t = now * 2.2 - i * .09;
            points.add(new Point(new Vec3d(Math.sin(t) * 2, Math.sin(t * 2) * .6 - .8, Math.cos(t) * .6), i));
        }
        camera = new Vec3d(0, 0, 40);
        ctx.draw();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy, 300);
        float k = size / 5.5f;
        ctx.getMatrices().scale(k, -k, 1);
        ctx.getMatrices().translate(camera.x, camera.y, 0);
        ctx.getMatrices().translate(0, 0, camera.z);
        matrix = ctx.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        if (type == 7) RenderSystem.defaultBlendFunc();
        else RenderSystem.blendFunc(770, 1);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < points.size() - 1; i++) {
            segment(type, style, points, i, now * style.speed, i / 27f, (i + 1) / 27f);
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        ctx.getMatrices().pop();
    }
}
