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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Hit e kill effects desenhados com geometria própria. */
public final class Effects {
    private record Fx(boolean kill, int type, Vec3d pos, long start, ItemStyle style, Object world) {}

    private static final List<Fx> ACTIVE = new ArrayList<>();
    private static BufferBuilder buffer;
    private static Matrix4f matrix;
    private static Vec3d camera;

    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Effects::render);
    }

    /** category 8 = kill, 9 = hit (mesmas chaves do editor). */
    public static void spawn(boolean kill, int type, Vec3d pos) {
        if (type <= 0) return;
        if (ACTIVE.size() >= 12) ACTIVE.remove(0);
        ACTIVE.add(new Fx(kill, type, pos, System.currentTimeMillis(), ItemStyle.of(kill ? 8 : 9, type),
                MinecraftClient.getInstance().world));
    }

    private static void render(WorldRenderContext context) {
        if (ACTIVE.isEmpty()) return;
        long now = System.currentTimeMillis();
        Object world = MinecraftClient.getInstance().world;
        ACTIVE.removeIf(f -> f.world() != world || progress(f, now) >= 1f);
        if (ACTIVE.isEmpty()) return;
        camera = context.camera().getPos();
        matrix = context.matrixStack().peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (Fx f : ACTIVE) draw(f, progress(f, now));
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static float progress(Fx f, long now) {
        float duration = (f.kill() ? 1800f : 450f) / Math.max(.2f, f.style().speed);
        return (now - f.start()) / duration;
    }

    private static void draw(Fx f, float p) {
        ItemStyle st = f.style();
        double s = st.scale;
        float fade = (1 - p * p) * st.alpha;
        Vec3d c = f.pos();
        Random r = new Random(f.start());
        if (!f.kill()) {
            int[] colors = {0xC00010, 0x60D0FF, 0xFFF080, 0xFF4090, 0x9030FF, 0xD060FF, 0xFF8020, 0xFFFFFF};
            int color = st.custom ? st.color1 : colors[f.type() - 1];
            int second = st.custom ? st.color2 : 0xFFFFFF;
            c = c.add(0, 1.1, 0);
            if (f.type() == 2) { // elétrico
                for (int i = 0; i < 7; i++) bolt(c, c.add(dir(r).multiply(.9 * s)), color, fade, r);
            } else {
                for (int i = 0; i < 12; i++) {
                    Vec3d d = dir(r);
                    Vec3d at = c.add(d.multiply((.2 + p * .9) * s));
                    if (f.type() == 3 || f.type() == 4 || f.type() == 6) {
                        if (i % 2 == 0) sprite(at, .13 * s * (1 - p * .5), f.type() == 4 ? 4 : 10, color, fade, p * 4 + i);
                    } else {
                        line(at, at.add(d.multiply(.35 * s * (1 - p))), .03 * s, i % 3 == 0 ? second : color, fade);
                    }
                }
                ring(c, (.2 + p * .8) * s, .06 * s, second, fade * .7f);
            }
            return;
        }
        int[] colors = {0x80D8FF, 0xFF8020, 0x6020C0, 0xFF5010, 0xB040FF, 0xFF4090, 0x60F0FF, 0xFFE040,
                0xD8E8FF, 0xFF60C0, 0x9030FF, 0xFFD030, 0xC00010, 0xFFFFFF};
        int color = st.custom ? st.color1 : colors[f.type() - 1];
        int second = st.custom ? st.color2 : 0xFFFFFF;
        switch (f.type()) {
            case 1 -> { // raio do céu
                Random b = new Random(f.start() + (long) (p * 12));
                for (int i = 0; i < 3; i++) bolt(c.add(0, 14 * s, 0), c, i == 0 ? second : color, fade, b);
                ring(c.add(0, .05, 0), p * 4 * s, .3 * s, color, fade);
            }
            case 2, 5 -> { // explosão e dragão
                for (int i = 0; i < 50; i++) {
                    Vec3d at = c.add(0, 1, 0).add(dir(r).multiply(Math.sqrt(p) * (1.5 + r.nextDouble()) * s));
                    sprite(at, .25 * s * (1 - p), f.type() == 5 ? 4 : 10, i % 3 == 0 ? second : color, fade, p * 5 + i);
                }
                for (int i = 0; i < 3; i++) ring(c.add(0, .2 + i * .6, 0), p * (3 - i * .6) * s, .15 * s, color, fade);
            }
            case 3 -> { // buraco negro
                Vec3d mid = c.add(0, 1.2, 0);
                sprite(mid, .55 * s * Math.sin(p * Math.PI), 16, 0x000000, st.alpha, 0);
                for (int i = 0; i < 40; i++) {
                    double a = i * .7 + p * 14, rad = (1 - p) * (1 + i % 5 * .5) * s;
                    Vec3d at = mid.add(Math.cos(a) * rad, Math.sin(a * .5) * rad * .3, Math.sin(a) * rad);
                    line(at, at.add(mid.subtract(at).multiply(.25)), .04 * s, color, fade);
                }
                ring(mid, .8 * s, .12 * s, second, fade);
            }
            case 4 -> { // meteoro
                float fall = Math.min(1, p * 2);
                Vec3d rock = c.add(5 * (1 - fall) * s, 9 * (1 - fall) * s, 0);
                if (p < .5f) {
                    sprite(rock, .6 * s, 8, color, st.alpha, p * 9);
                    line(rock, rock.add(2 * s, 3.6 * s, 0), .35 * s, 0xFFD040, .7f * st.alpha);
                } else {
                    float q = (p - .5f) * 2;
                    ring(c.add(0, .1, 0), q * 4 * s, .4 * s, color, fade);
                    for (int i = 0; i < 25; i++) sprite(c.add(dir(r).multiply(q * 2.5 * s)), .2 * s * (1 - q), 4, color, fade, i);
                }
            }
            case 6, 12 -> { // corações e confete
                for (int i = 0; i < 40; i++) {
                    Vec3d at = c.add((r.nextDouble() - .5) * 3 * s, (3 + r.nextDouble() * 2 - p * 3.5) * s,
                            (r.nextDouble() - .5) * 3 * s);
                    if (f.type() == 6) heart(at, .18 * s, color, fade);
                    else sprite(at, .1 * s, 4, java.awt.Color.HSBtoRGB(r.nextFloat(), .9f, 1) & 0xFFFFFF, fade, p * 20 + i);
                }
            }
            case 7, 9 -> { // almas e tornado
                int n = f.type() == 7 ? 7 : 4;
                for (int k = 0; k < n; k++) {
                    for (int i = 0; i < 18; i++) {
                        double a = p * 10 + k * Math.PI * 2 / n + i * .25, b = a + .25;
                        double rad = (f.type() == 7 ? .8 : .2 + i * .09) * s;
                        double y = f.type() == 7 ? p * 3 + i * .06 + k % 3 * .3 : i * .2 * s;
                        line(c.add(Math.cos(a) * rad, y, Math.sin(a) * rad), c.add(Math.cos(b) * rad, y + (f.type() == 7 ? .06 : .2), Math.sin(b) * rad),
                                .06 * s, k % 2 == 0 ? color : second, fade * (i / 18f + .2f));
                    }
                }
            }
            case 8, 14 -> { // fogos e arco-íris
                for (int i = 0; i < 60; i++) {
                    Vec3d d = dir(r);
                    Vec3d head = c.add(0, 2.5, 0).add(d.multiply(Math.sqrt(p) * 2.5 * s)).add(0, -p * p * 1.5, 0);
                    int col = f.type() == 14 ? java.awt.Color.HSBtoRGB(i / 60f, .9f, 1) & 0xFFFFFF : i % 2 == 0 ? color : second;
                    line(head, head.subtract(d.multiply(.6 * s * (1 - p))), .04 * s, col, fade);
                }
            }
            case 10 -> { // ender
                for (int i = 0; i < 30; i++) {
                    Vec3d at = c.add(0, 1, 0).add(dir(r).multiply((.4 + p * 2) * s));
                    sprite(at, .17 * s * (1 - p), 4, i % 2 == 0 ? 0x9030FF : 0x200040, fade, p * 8 + i);
                }
                for (int i = 0; i < 4; i++) ring(c.add(0, i * .6 + p, 0), (1 - p) * 1.6 * s, .1 * s, color, fade);
            }
            case 11 -> { // totem
                for (int i = 0; i < 45; i++) {
                    double a = i * 2.4 + p * 6, rad = p * (1 + i % 4 * .4) * s;
                    sprite(c.add(Math.cos(a) * rad, 1 + Math.sin(i) * .5 + p * 2 * (i % 3) * .4, Math.sin(a) * rad),
                            .14 * s * (1 - p), 10, i % 3 == 0 ? 0x40E060 : color, fade, p * 6);
                }
            }
            default -> { // sangue
                for (int i = 0; i < 55; i++) {
                    Vec3d d = dir(r);
                    Vec3d at = c.add(0, 1.2, 0).add(d.multiply(p * 2 * s)).add(0, -p * p * 2.5, 0);
                    line(at, at.subtract(d.multiply(.25 * s)).add(0, .1, 0), .05 * s, color, fade);
                }
            }
        }
    }

    private static Vec3d dir(Random r) {
        return new Vec3d(r.nextDouble() - .5, r.nextDouble() - .5, r.nextDouble() - .5).normalize();
    }

    private static Vec3d right(Vec3d p) {
        return camera.subtract(p).crossProduct(new Vec3d(0, 1, 0)).normalize();
    }

    private static void line(Vec3d a, Vec3d b, double w, int color, float alpha) {
        Vec3d side = b.subtract(a).crossProduct(camera.subtract(a)).normalize().multiply(w);
        v(a.add(side), color, alpha);
        v(b.add(side), color, alpha);
        v(b.subtract(side), color, alpha);
        v(a.subtract(side), color, alpha);
    }

    private static void bolt(Vec3d from, Vec3d to, int color, float alpha, Random r) {
        Vec3d last = from;
        for (int i = 1; i <= 8; i++) {
            Vec3d next = from.lerp(to, i / 8.0);
            if (i < 8) next = next.add(dir(r).multiply(from.distanceTo(to) * .06));
            line(last, next, .04, color, alpha);
            last = next;
        }
    }

    /** Forma virada para a câmera: 4 = losango, 8/16 = disco, 10 = estrela. */
    private static void sprite(Vec3d c, double radius, int corners, int color, float alpha, double spin) {
        Vec3d right = right(c), up = right.crossProduct(camera.subtract(c)).normalize();
        for (int k = 0; k < corners; k++) {
            double a = spin + k * Math.PI * 2 / corners, b = spin + (k + 1) * Math.PI * 2 / corners;
            double ra = corners == 10 && k % 2 == 1 ? radius * .45 : radius;
            double rb = corners == 10 && k % 2 == 0 ? radius * .45 : radius;
            v(c, color, alpha);
            v(c.add(right.multiply(Math.cos(a) * ra)).add(up.multiply(Math.sin(a) * ra)), color, alpha);
            v(c.add(right.multiply(Math.cos(b) * rb)).add(up.multiply(Math.sin(b) * rb)), color, alpha);
            v(c, color, alpha);
        }
    }

    private static void heart(Vec3d c, double size, int color, float alpha) {
        Vec3d right = right(c).multiply(size);
        Vec3d up = new Vec3d(0, size, 0);
        for (int side = -1; side <= 1; side += 2) {
            v(c.subtract(up), color, alpha);
            v(c.add(right.multiply(side)).add(up.multiply(.2)), color, alpha);
            v(c.add(right.multiply(side * .5)).add(up.multiply(.8)), color, alpha);
            v(c.add(up.multiply(.35)), color, alpha);
        }
    }

    private static void ring(Vec3d c, double radius, double thick, int color, float alpha) {
        for (int i = 0; i < 32; i++) {
            double a = i * MathHelper.TAU / 32, b = (i + 1) * MathHelper.TAU / 32;
            v(c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), color, alpha);
            v(c.add(Math.cos(b) * radius, 0, Math.sin(b) * radius), color, alpha);
            v(c.add(Math.cos(b) * (radius + thick), 0, Math.sin(b) * (radius + thick)), color, 0);
            v(c.add(Math.cos(a) * (radius + thick), 0, Math.sin(a) * (radius + thick)), color, 0);
        }
    }

    private static void v(Vec3d p, int c, float alpha) {
        buffer.vertex(matrix, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z))
                .color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f,
                        Math.max(0f, Math.min(1f, alpha)))
                .next();
    }

    /** Exemplo em repetição dentro do menu. */
    public static void preview(net.minecraft.client.gui.DrawContext ctx, boolean kill, int type, int cx, int cy, int size) {
        if (type <= 0) return;
        ItemStyle style = ItemStyle.of(kill ? 8 : 9, type);
        long period = kill ? 2200 : 900;
        long now = System.currentTimeMillis();
        long start = now - now % period;
        float duration = (kill ? 1800f : 450f) / Math.max(.2f, style.speed);
        float progress = (now - start) / duration;
        if (progress >= 1) return;
        camera = new Vec3d(0, 1, 40);
        ctx.draw();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy, 300);
        float k = size / (kill ? 8f : 3.5f);
        ctx.getMatrices().scale(k, -k, 1);
        ctx.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(18));
        ctx.getMatrices().translate(camera.x, camera.y, 0);
        ctx.getMatrices().translate(0, 0, camera.z);
        matrix = ctx.getMatrices().peek().getPositionMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        draw(new Fx(kill, type, new Vec3d(0, -1, 0), start, style, null), progress);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        ctx.getMatrices().pop();
    }
}
