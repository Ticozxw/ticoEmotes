package com.tico.emotes.client;

import com.tico.emotes.TicoEmotes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Cosméticos 3D feitos de caixas e placas coloridas. Medidas em pixels do modelo; y cresce para baixo. */
public class CosmeticFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public static final String[] WINGS = {"Nenhuma", "Angelical", "Demoníaca", "Dragão", "Cristal", "Mecânica"};
    public static final String[] HATS = {"Nenhum", "Coroa", "Boné", "Cartola", "Bruxo", "Chifres", "Auréola",
            "Óculos", "Máscara"};
    public static final String[] CAPES = {"Nenhuma", "Roxa", "Vermelha", "Azul", "Dourada", "Arco-íris"};
    public static final String[] PETS = {"Nenhum", "Dragãozinho", "Fantasma", "Slime", "Robô"};

    public static final String[] HANDS = {"Nenhum", "Fogo", "Energia", "Contorno", "Gradiente"};
    public static final String[] SWINGS = {"Nenhum", "Roxo", "Azul", "Vermelho", "Arco-íris"};
    public static final String[] GHOSTS = {"Nenhuma", "Roxa", "Azul", "Vermelha", "Branca"};
    public static final String[] AURAS = {"Nenhuma", "Energia", "Elétrica", "Demoníaca", "Angelical",
            "Cósmica", "Fogo", "Sombras", "Cristais", "Holográfica", "Plasma"};
    public static final String[] WALKS = {"Normal", "Ninja", "Zumbi", "Robô", "Gingado", "Herói"};

    private static final Identifier WHITE = new Identifier(TicoEmotes.MOD_ID, "textures/branco.png");
    private static final int GLOW = 0xF000F0;

    private MatrixStack stack;
    private VertexConsumer out;
    private int light;
    private int alpha = 255;
    private ItemStyle style = new ItemStyle();
    private boolean own;
    private float clock;

    /** Escolhe os ajustes do item e devolve o tempo dele. Os dos outros jogadores ficam no padrão. */
    private float use(int category, int item) {
        style = own ? ItemStyle.of(category, item) : new ItemStyle();
        alpha = 255;
        return style.animate ? clock * style.speed : 0f;
    }

    /** Posição, rotação e tamanho do item atual (unidades em pixels do modelo). */
    private void place() {
        stack.translate(style.x, -style.y, style.z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(style.rotation));
        stack.scale(style.scale * style.width, style.scale * style.height, style.scale * style.width);
    }

    private int recolor(int c) {
        if (!style.custom) return c;
        int light = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
        return light > 150 ? style.color1 : light > 70 ? style.color2 : style.color3;
    }

    public CosmeticFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int lightLevel, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float progress, float headYaw, float headPitch) {
        int[] look = Looks.of(player.getUuid());
        if (look == null || player.isInvisible()) return;
        stack = matrices;
        light = lightLevel;
        clock = player.age + tickDelta;
        own = player == MinecraftClient.getInstance().player;
        out = consumers.getBuffer(RenderLayer.getEntityTranslucent(WHITE));

        if (look[6] > 0) {
            use(6, look[6]);
            ghosts(look[6], player, tickDelta);
        }
        if (look[4] > 0) hands(look[4], use(4, look[4]));
        if (look[5] > 0) {
            use(5, look[5]);
            swing(look[5], player, tickDelta);
        }
        if (look[7] > 0) aura(look[7], use(7, look[7]));
        if (look[1] > 0) {
            float time = use(1, look[1]);
            matrices.push();
            getContextModel().head.rotate(matrices);
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            place();
            hat(look[1], time);
            matrices.pop();
        }
        matrices.push();
        getContextModel().body.rotate(matrices);
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        boolean moving = limbDistance > 0.1f || !player.isOnGround();
        if (look[2] > 0) {
            float time = use(2, look[2]);
            matrices.push();
            place();
            cape(look[2], time, Math.min(1f, limbDistance));
            matrices.pop();
        }
        if (look[0] > 0) {
            float time = use(0, look[0]);
            float flap = 22f + style.opening + (moving ? 28f : 10f) * MathHelper.sin(time * (moving ? 0.45f : 0.12f));
            for (int side = -1; side <= 1; side += 2) {
                matrices.push();
                matrices.translate(side * (1.5f + style.x), 3f - style.y, 3.2f + style.z);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * (flap + style.rotation)));
                matrices.scale(style.scale * style.width, style.scale * style.height, style.scale);
                wing(look[0], side, time);
                matrices.pop();
            }
        }
        matrices.pop();
        if (look[3] > 0) {
            float time = use(3, look[3]);
            matrices.push();
            matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
            matrices.translate(13f, -3f + 2f * MathHelper.sin(time * 0.12f), 3f);
            place();
            pet(look[3], time);
            matrices.pop();
        }
    }

    private void wing(int type, int s, float time) {
        if (type == 1) { // penas em três camadas
            box(s > 0 ? 0 : -13, -1, 0, 13, 2, 1, 0xFFFFFF, light);
            for (int i = 0; i < 8; i++) {
                float len = 6 + i * 1.3f - (i == 7 ? 3 : 0), x = s * (1 + i * 1.9f);
                box(x - 1, -i * .5f, 0, 2, len, .6f, 0xF4F4FF, light);
                box(x - 1, -i * .5f, -.4f, 2, len * .55f, .6f, 0xD8DCF0, light);
            }
        } else if (type == 2 || type == 3) { // osso e membrana
            int bone = type == 2 ? 0x2A1010 : 0x1E4A22, skin = type == 2 ? 0x8A1220 : 0x3F9A45;
            float k = type == 3 ? 1.3f : 1f;
            float[][] tips = {{17, -8}, {18, 2}, {13, 9}, {7, 12}};
            quad(0, 0, 0, s * 9 * k, -6 * k, 0, s * tips[0][0] * k, tips[0][1] * k, 0, s * 9 * k, -6 * k, 0, bone, light);
            for (int i = 0; i < tips.length - 1; i++) {
                quad(s * 9 * k, -6 * k, .2f, s * tips[i][0] * k, tips[i][1] * k, .2f,
                        s * (tips[i][0] + tips[i + 1][0]) * .4f * k, (tips[i][1] + tips[i + 1][1]) * .45f * k, .2f,
                        s * tips[i + 1][0] * k, tips[i + 1][1] * k, .2f, skin, light);
            }
            quad(0, 0, .3f, s * 9 * k, -6 * k, .3f, s * 7 * k, 12 * k, .3f, 0, 7, .3f, skin, light);
            for (float[] tip : tips) line(s * 9 * k, -6 * k, s * tip[0] * k, tip[1] * k, .7f, bone, light);
            line(0, 0, s * 9 * k, -6 * k, 1.4f, bone, light);
        } else if (type == 4) { // cristais flutuando, brilhantes
            for (int i = 0; i < 6; i++) {
                float x = s * (3 + i * 2.7f), y = -i * 1.5f + .8f * MathHelper.sin(time * .15f + i);
                float h = 5 + (i % 3) * 2;
                quad(x, y - h * .5f, 0, x + s * 1.6f, y, 0, x, y + h, 0, x - s * 1.6f, y, 0,
                        i % 2 == 0 ? 0x60F0FF : 0xB090FF, GLOW);
            }
        } else { // mecânica
            line(0, 0, s * 9, -6, 2f, 0x707884, light);
            line(s * 9, -6, s * 18, -3, 1.6f, 0x8A929E, light);
            for (int i = 0; i < 7; i++) {
                float x = s * (3 + i * 2.4f), y = i < 3 ? -2 - i * 1.7f : -5.5f + (i - 3) * .6f;
                box(x - .7f, y, 0, 1.4f, 9 + (i % 2) * 2, .8f, 0xB8C0CC, light);
                box(x - .5f, y + 9 + (i % 2) * 2, 0, 1, 1.5f, 1, 0xFF3040, GLOW);
            }
        }
    }

    private void hat(int type, float time) {
        switch (type) {
            case 1 -> {
                ring(0, -8.8f, 4.4f, 1.8f, 1f, 16, 0xFFC820, light);
                for (int i = 0; i < 8; i++) {
                    float a = i * MathHelper.PI / 4, x = 4.4f * MathHelper.cos(a), z = 4.4f * MathHelper.sin(a);
                    box(x - .6f, -11.5f, z - .6f, 1.2f, 2.8f, 1.2f, 0xFFD840, light);
                    box(x - .4f, -12.4f, z - .4f, .8f, .9f, .8f, i % 2 == 0 ? 0xFF2040 : 0x30A0FF, GLOW);
                }
            }
            case 2 -> {
                box(-4.5f, -10, -4.5f, 9, 2.6f, 9, 0x7030D0, light);
                box(-4, -8, -8.5f, 8, .8f, 4, 0x4A1A90, light);
                box(-1, -10.6f, -1, 2, .8f, 2, 0xFFFFFF, light);
            }
            case 3 -> {
                box(-6, -8.8f, -6, 12, 1, 12, 0x101014, light);
                box(-3.8f, -16, -3.8f, 7.6f, 7.4f, 7.6f, 0x15151C, light);
                box(-4, -10.4f, -4, 8, 1.6f, 8, 0xB01830, light);
            }
            case 4 -> {
                box(-7, -8.8f, -7, 14, .9f, 14, 0x2A1650, light);
                for (int i = 0; i < 6; i++) {
                    float w = 8.4f - i * 1.4f;
                    box(-w / 2, -11 - i * 2.1f, -w / 2 + i * i * .14f, w, 2.3f, w, 0x3C2070, light);
                }
                box(-1, -11.2f, -4.6f, 2, 2, .5f, 0xFFE040, GLOW);
            }
            case 5 -> {
                for (int s = -1; s <= 1; s += 2) {
                    box(s * 3.5f - 1, -10, -2, 2, 2.4f, 2, 0x501018, light);
                    box(s * 4.6f - .75f, -11.8f, -1.8f, 1.5f, 2.2f, 1.5f, 0x8A1820, light);
                    box(s * 5.1f - .5f, -13.4f, -1.6f, 1, 2, 1, 0xE04030, light);
                }
            }
            case 6 -> ring(0, -12 + .6f * MathHelper.sin(time * .1f), 5, .8f, 1.2f, 24, 0xFFF080, GLOW);
            case 7 -> {
                box(-3.8f, -5, -4.7f, 3, 2, .4f, 0x101018, light);
                box(.8f, -5, -4.7f, 3, 2, .4f, 0x101018, light);
                box(-.8f, -4.6f, -4.7f, 1.6f, .5f, .4f, 0xC0C0D0, light);
                box(-4.5f, -4.8f, -4.6f, .5f, .6f, 5, 0xC0C0D0, light);
                box(4, -4.8f, -4.6f, .5f, .6f, 5, 0xC0C0D0, light);
            }
            default -> {
                box(-4.2f, -4.2f, -4.7f, 8.4f, 4.4f, .5f, 0x16161C, light);
                box(-3, -2.4f, -5, 6, .6f, .4f, 0x9D4DFF, GLOW);
            }
        }
    }

    private void cape(int type, float time, float speed) {
        int[] colors = {0x7030D0, 0xC01828, 0x1850C0, 0xE0A818};
        float y = 0, z = 2.6f;
        for (int i = 0; i < 10; i++) {
            float angle = .12f + speed * .9f + .06f * MathHelper.sin(time * .25f - i * .6f) * (1 + speed * 2);
            float ny = y + 1.6f * MathHelper.cos(angle), nz = z + 1.6f * MathHelper.sin(angle);
            int color = type == 5 ? java.awt.Color.HSBtoRGB((i / 10f + time * .01f) % 1f, .85f, 1f) & 0xFFFFFF
                    : colors[type - 1];
            quad(-4.5f, y, z, 4.5f, y, z, 4.5f, ny, nz, -4.5f, ny, nz, color, light);
            quad(-1, y, z + .15f, 1, y, z + .15f, 1, ny, nz + .15f, -1, ny, nz + .15f, 0xF0F0FF, light);
            y = ny;
            z = nz;
        }
    }

    private void pet(int type, float time) {
        float flap = 2.5f * MathHelper.sin(time * .6f);
        switch (type) {
            case 1 -> {
                box(-2, -1.5f, -3, 4, 3, 6, 0x8A30D0, light);
                box(-2, -4, -6, 4, 3.5f, 3.5f, 0x9D4DFF, light);
                box(-1.6f, -3, -6.2f, .8f, .8f, .3f, 0xFFE040, GLOW);
                box(.8f, -3, -6.2f, .8f, .8f, .3f, 0xFFE040, GLOW);
                box(-1, -.5f, 3, 2, 1.2f, 4, 0x8A30D0, light);
                for (int s = -1; s <= 1; s += 2) {
                    quad(s * 2, -1, -1, s * 7, -3 + flap, -2, s * 7, -1 + flap, 2, s * 2, -.5f, 2, 0x5A1890, light);
                }
            }
            case 2 -> {
                box(-3, -4, -3, 6, 6, 6, 0xE8F4FF, GLOW);
                for (int i = 0; i < 3; i++) box(-3 + i * 2.3f, 2, -1, 1.4f, 1.5f + MathHelper.sin(time * .3f + i), 2, 0xE8F4FF, GLOW);
                box(-1.8f, -2.5f, -3.3f, 1, 1.6f, .4f, 0x102040, light);
                box(.8f, -2.5f, -3.3f, 1, 1.6f, .4f, 0x102040, light);
            }
            case 3 -> {
                float sq = .8f * MathHelper.sin(time * .25f);
                box(-3 - sq / 2, -3 + sq, -3 - sq / 2, 6 + sq, 6 - sq, 6 + sq, 0x60D060, light);
                box(-2, -1.5f, -3.9f, 1.2f, 1.2f, .5f, 0x103010, light);
                box(.8f, -1.5f, -3.9f, 1.2f, 1.2f, .5f, 0x103010, light);
            }
            default -> {
                box(-2.5f, -4, -2.5f, 5, 4, 5, 0xB0B8C4, light);
                box(-1.8f, .3f, -1.8f, 3.6f, 3, 3.6f, 0x707884, light);
                box(-1.8f, -2.8f, -2.8f, 3.6f, 1.2f, .4f, 0x30F0FF, GLOW);
                box(-.2f, -6, -.2f, .4f, 2, .4f, 0x707884, light);
                box(-.6f, -6.8f, -.6f, 1.2f, 1, 1.2f, 0xFF3040, GLOW);
            }
        }
    }

    /** Cópias transparentes nas posições por onde o jogador acabou de passar. */
    private void ghosts(int type, AbstractClientPlayerEntity player, float tickDelta) {
        java.util.Deque<net.minecraft.util.math.Vec3d> past = Looks.history(player.getUuid());
        if (past == null) return;
        int color = new int[]{0x9D4DFF, 0x3090FF, 0xFF3040, 0xFFFFFF}[type - 1];
        net.minecraft.util.math.Vec3d now = player.getLerpedPos(tickDelta);
        double angle = Math.toRadians(180 - MathHelper.lerpAngleDegrees(tickDelta, player.prevBodyYaw, player.bodyYaw));
        double cos = Math.cos(angle), sin = Math.sin(angle);
        int i = 0;
        for (net.minecraft.util.math.Vec3d old : past) {
            if (++i % 4 != 0) continue;
            double dx = old.x - now.x, dy = old.y - now.y, dz = old.z - now.z;
            if (dx * dx + dy * dy + dz * dz < 0.2) continue;
            stack.push();
            stack.translate(-(dx * cos - dz * sin) / 0.9375, -dy / 0.9375, (dx * sin + dz * cos) / 0.9375);
            stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
            alpha = 110 - i * 7;
            box(-4, -8, -4, 8, 8, 8, color, GLOW);
            box(-4, 0, -2, 8, 12, 4, color, GLOW);
            box(-8, 0, -2, 4, 12, 4, color, GLOW);
            box(4, 0, -2, 4, 12, 4, color, GLOW);
            box(-4, 12, -2, 4, 12, 4, color, GLOW);
            box(0, 12, -2, 4, 12, 4, color, GLOW);
            stack.pop();
        }
    }

    private void hands(int type, float time) {
        for (int s = -1; s <= 1; s += 2) {
            stack.push();
            (s < 0 ? getContextModel().rightArm : getContextModel().leftArm).rotate(stack);
            stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
            place();
            float cx = s;
            if (type == 1) {
                for (int i = 0; i < 6; i++) {
                    float rise = (time * .12f + i / 6f) % 1f, size = 2.2f * (1 - rise);
                    alpha = (int) (220 * (1 - rise));
                    box(cx + 2 * MathHelper.sin(i * 2.1f) - size / 2, 10 - rise * 8, 2 * MathHelper.cos(i * 2.1f) - size / 2,
                            size, size, size, rise < .5f ? 0xFFD030 : 0xFF4010, GLOW);
                }
            } else if (type == 2) {
                alpha = 200;
                for (int i = 0; i < 4; i++) {
                    float a = time * .3f + i * MathHelper.HALF_PI;
                    box(cx + 3 * MathHelper.cos(a) - .5f, 8 + MathHelper.sin(a * 2), 3 * MathHelper.sin(a) - .5f,
                            1, 1, 1, 0x40E0FF, GLOW);
                }
            } else if (type == 3) {
                alpha = 90;
                box(cx - 2.4f, 5.6f, -2.4f, 4.8f, 4.8f, 4.8f, 0xB060FF, GLOW);
            } else {
                for (int i = 0; i < 5; i++) {
                    alpha = 50 + i * 30;
                    int color = java.awt.Color.HSBtoRGB((time * .01f + i * .08f) % 1f, .8f, 1f) & 0xFFFFFF;
                    box(cx - 2.3f, i * 2, -2.3f, 4.6f, 2, 4.6f, color, GLOW);
                }
            }
            stack.pop();
        }
    }

    /** Arco luminoso enquanto a espada é balançada. */
    private void swing(int type, AbstractClientPlayerEntity player, float tickDelta) {
        float progress = player.getHandSwingProgress(tickDelta);
        if (progress <= 0 || !(player.getMainHandStack().getItem() instanceof net.minecraft.item.SwordItem)) return;
        stack.push();
        stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        place();
        float start = -2.6f, sweep = 2.4f * Math.min(1f, progress * 1.5f);
        for (int i = 0; i < 12; i++) {
            float a = start + sweep * i / 12f, b = start + sweep * (i + 1) / 12f;
            int color = type == 4 ? java.awt.Color.HSBtoRGB(i / 12f, .9f, 1f) & 0xFFFFFF
                    : new int[]{0x9D4DFF, 0x30A0FF, 0xFF3040}[type - 1];
            alpha = (int) (230 * (i + 1) / 12f * (1 - progress * .6f));
            quad(-6, 2 + 12 * MathHelper.cos(a), 12 * MathHelper.sin(a), -6, 2 + 22 * MathHelper.cos(a), 22 * MathHelper.sin(a),
                    -6, 2 + 22 * MathHelper.cos(b), 22 * MathHelper.sin(b), -6, 2 + 12 * MathHelper.cos(b), 12 * MathHelper.sin(b),
                    color, GLOW);
        }
        stack.pop();
    }

    /** Traço 3D: duas placas cruzadas entre dois pontos. */
    private void seg(float x0, float y0, float z0, float x1, float y1, float z1, float w, int color) {
        quad(x0 - w, y0, z0, x0 + w, y0, z0, x1 + w, y1, z1, x1 - w, y1, z1, color, GLOW);
        quad(x0, y0, z0 - w, x0, y0, z0 + w, x1, y1, z1 + w, x1, y1, z1 - w, color, GLOW);
    }

    private void gem(float x, float y, float z, float r, float h, int color) {
        for (int i = 0; i < 4; i++) {
            float a = i * MathHelper.HALF_PI, b = a + MathHelper.HALF_PI;
            float x0 = x + r * MathHelper.cos(a), z0 = z + r * MathHelper.sin(a);
            float x1 = x + r * MathHelper.cos(b), z1 = z + r * MathHelper.sin(b);
            quad(x, y - h, z, x0, y, z0, x1, y, z1, x, y - h, z, i % 2 == 0 ? color : shade(color, .7f), GLOW);
            quad(x, y + h, z, x0, y, z0, x1, y, z1, x, y + h, z, shade(color, .55f), GLOW);
        }
    }

    private void aura(int type, float t) {
        stack.push();
        stack.scale(1 / 16f, 1 / 16f, 1 / 16f);
        // Escala em volta do chão, para a aura não afundar.
        stack.translate(0, 24, 0);
        place();
        stack.translate(0, -24, 0);
        int n = Math.max(2, Math.round(8 * style.amount));
        switch (type) {
            case 1 -> { // energia: fitas que sobem onduladas
                alpha = 150;
                for (int i = 0; i < n; i++) {
                    float a = i * MathHelper.TAU / n + t * .03f;
                    for (int k = 0; k < 10; k++) {
                        float r0 = 10 + 1.5f * MathHelper.sin(t * .2f - k + i), r1 = 10 + 1.5f * MathHelper.sin(t * .2f - k - 1 + i);
                        alpha = 210 - k * 20;
                        seg(r0 * MathHelper.cos(a + k * .08f), 24 - k * 3.4f, r0 * MathHelper.sin(a + k * .08f),
                                r1 * MathHelper.cos(a + (k + 1) * .08f), 20.6f - k * 3.4f, r1 * MathHelper.sin(a + (k + 1) * .08f),
                                .45f, k < 4 ? 0x7030D0 : 0xC080FF);
                    }
                }
            }
            case 2 -> { // elétrica: raios quebrados
                for (int i = 0; i < n; i++) {
                    java.util.Random r = new java.util.Random(i * 91L + (long) (t * .35f));
                    float a = r.nextFloat() * MathHelper.TAU, y = r.nextFloat() * 28 - 6;
                    float px = 9 * MathHelper.cos(a), pz = 9 * MathHelper.sin(a);
                    for (int k = 0; k < 5; k++) {
                        a += (r.nextFloat() - .5f);
                        float nx = (7 + r.nextFloat() * 5) * MathHelper.cos(a), nz = (7 + r.nextFloat() * 5) * MathHelper.sin(a);
                        float ny = y + r.nextFloat() * 5 - 1;
                        seg(px, y, pz, nx, ny, nz, .25f, k % 2 == 0 ? 0xFFFFFF : 0x50C0FF);
                        px = nx;
                        y = ny;
                        pz = nz;
                    }
                }
            }
            case 3 -> { // demoníaca: espinhos no chão
                ring(0, 23.5f, 10, .3f, 1, 36, 0x8A0010, GLOW);
                for (int i = 0; i < n * 2; i++) {
                    float a = i * MathHelper.TAU / (n * 2) - t * .02f, h = 6 + 5 * Math.abs(MathHelper.sin(t * .1f + i * 1.7f));
                    gem(12 * MathHelper.cos(a), 24 - h / 2, 12 * MathHelper.sin(a), 1.2f, h / 2, i % 2 == 0 ? 0xE01020 : 0x500008);
                }
            }
            case 4 -> { // angelical: dois halos e penas caindo
                ring(0, -13, 6, .6f, 1.1f, 30, 0xFFF0A0, GLOW);
                ring(0, 22, 12, .4f, .9f, 40, 0xFFFFFF, GLOW);
                for (int i = 0; i < n; i++) {
                    float a = i * 2.4f + t * .02f, y = (t * .25f + i * 5.3f) % 36 - 12;
                    float px = 11 * MathHelper.cos(a), pz = 11 * MathHelper.sin(a);
                    seg(px, y, pz, px + 1.5f, y + 3, pz, .6f, 0xFFFFFF);
                }
            }
            case 5 -> { // cósmica: órbitas inclinadas com planetas
                for (int k = 0; k < 3; k++) {
                    stack.push();
                    stack.translate(0, 9, 0);
                    stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(k * 60 + t));
                    stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25 + k * 15));
                    alpha = 170;
                    ring(0, 0, 13 + k, .25f, .5f, 44, 0x6A50FF, GLOW);
                    alpha = 255;
                    float a = t * .12f + k * 2;
                    gem((13 + k) * MathHelper.cos(a), 0, (13 + k) * MathHelper.sin(a), 1.4f, 1.4f, k == 1 ? 0xFFC060 : 0x60E0FF);
                    stack.pop();
                }
            }
            case 6 -> { // fogo: línguas de chama
                for (int i = 0; i < n * 2; i++) {
                    float a = i * MathHelper.TAU / (n * 2), h = 10 + 7 * MathHelper.sin(t * .4f + i * 2.3f);
                    float px = 9 * MathHelper.cos(a), pz = 9 * MathHelper.sin(a), sway = MathHelper.sin(t * .3f + i);
                    alpha = 180;
                    quad(px - 2, 24, pz, px + 2, 24, pz, px + sway, 24 - h, pz, px + sway, 24 - h, pz, 0xFF5010, GLOW);
                    quad(px - 1, 24, pz * 1.02f, px + 1, 24, pz * 1.02f, px + sway, 24 - h * .6f, pz, px + sway, 24 - h * .6f, pz, 0xFFE040, GLOW);
                }
            }
            case 7 -> { // sombras: massas escuras subindo
                for (int i = 0; i < n * 3; i++) {
                    float rise = (t * .015f + i * .137f) % 1f, a = i * 2.4f + t * .03f, size = 2 + 3 * rise;
                    alpha = (int) (170 * (1 - rise));
                    gem(10 * MathHelper.cos(a), 24 - rise * 32, 10 * MathHelper.sin(a), size, size, 0x100818);
                }
            }
            case 8 -> { // cristais flutuantes
                for (int i = 0; i < n; i++) {
                    float a = i * MathHelper.TAU / n + t * .05f;
                    alpha = 220;
                    gem(13 * MathHelper.cos(a), 10 + 8 * MathHelper.sin(t * .08f + i * 1.9f), 13 * MathHelper.sin(a),
                            1.6f, 3.2f, i % 2 == 0 ? 0x70F0FF : 0xD080FF);
                }
            }
            case 9 -> { // holográfica: anéis de varredura e colunas
                for (int k = 0; k < 4; k++) {
                    float y = 24 - ((t * .5f + k * 9) % 36);
                    alpha = 150;
                    ring(0, y, 11, .25f, .5f, 40, 0x40FFE0, GLOW);
                }
                alpha = 90;
                for (int i = 0; i < n; i++) {
                    float a = i * MathHelper.TAU / n - t * .04f;
                    seg(11 * MathHelper.cos(a), 24, 11 * MathHelper.sin(a), 11 * MathHelper.cos(a), -12, 11 * MathHelper.sin(a), .15f, 0x40FFE0);
                }
            }
            default -> { // plasma: hélices entrelaçadas
                for (int k = 0; k < 3; k++) {
                    for (int i = 0; i < 40; i++) {
                        float a = i * .35f - t * .15f + k * MathHelper.TAU / 3, b = a + .35f;
                        alpha = 240 - i * 4;
                        seg(10 * MathHelper.cos(a), 24 - i * .9f, 10 * MathHelper.sin(a),
                                10 * MathHelper.cos(b), 23.1f - i * .9f, 10 * MathHelper.sin(b), .55f,
                                k == 0 ? 0xFF40C0 : k == 1 ? 0x9040FF : 0x40A0FF);
                    }
                }
            }
        }
        stack.pop();
    }

    private void ring(float cx, float y, float radius, float height, float thick, int n, int color, int l) {
        for (int i = 0; i < n; i++) {
            float a = i * MathHelper.TAU / n;
            box(cx + radius * MathHelper.cos(a) - thick / 2, y, radius * MathHelper.sin(a) - thick / 2,
                    thick, height, thick, color, l);
        }
    }

    private void line(float x0, float y0, float x1, float y1, float w, int color, int l) {
        float dx = x1 - x0, dy = y1 - y0, len = MathHelper.sqrt(dx * dx + dy * dy);
        float nx = -dy / len * w / 2, ny = dx / len * w / 2;
        for (float z = -.5f; z <= .6f; z += 1f) {
            quad(x0 + nx, y0 + ny, z, x1 + nx, y1 + ny, z, x1 - nx, y1 - ny, z, x0 - nx, y0 - ny, z, color, l);
        }
    }

    private void box(float x, float y, float z, float w, float h, float d, int c, int l) {
        float X = x + w, Y = y + h, Z = z + d;
        quad(x, y, z, X, y, z, X, Y, z, x, Y, z, c, l);
        quad(x, y, Z, X, y, Z, X, Y, Z, x, Y, Z, c, l);
        int side = shade(c, .78f);
        quad(x, y, z, x, y, Z, x, Y, Z, x, Y, z, side, l);
        quad(X, y, z, X, y, Z, X, Y, Z, X, Y, z, side, l);
        quad(x, y, z, X, y, z, X, y, Z, x, y, Z, c, l);
        quad(x, Y, z, X, Y, z, X, Y, Z, x, Y, Z, shade(c, .6f), l);
    }

    private static int shade(int c, float f) {
        return (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f);
    }

    private void quad(float x0, float y0, float z0, float x1, float y1, float z1,
                      float x2, float y2, float z2, float x3, float y3, float z3, int c, int l) {
        vertex(x0, y0, z0, c, l);
        vertex(x1, y1, z1, c, l);
        vertex(x2, y2, z2, c, l);
        vertex(x3, y3, z3, c, l);
    }

    private void vertex(float x, float y, float z, int c, int l) {
        Matrix4f m = stack.peek().getPositionMatrix();
        Matrix3f n = stack.peek().getNormalMatrix();
        int color = recolor(c);
        out.vertex(m, x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (alpha * style.alpha))
                .texture(.5f, .5f).overlay(OverlayTexture.DEFAULT_UV).light(style.glow ? GLOW : l)
                .normal(n, 0, -1, 0).next();
    }
}
