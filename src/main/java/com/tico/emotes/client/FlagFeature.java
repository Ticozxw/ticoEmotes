package com.tico.emotes.client;

import com.tico.emotes.TicoEmotes;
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
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Mastro e bandeira do emote Bandeirão. Medidas em pixels do modelo; y cresce para baixo, chão em 24. */
public class FlagFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Identifier TEXTURE = new Identifier(TicoEmotes.MOD_ID, "textures/bandeira.png");
    private static final int ROWS = 10, COLS = 8;
    private static final float TOP = -36f, HEIGHT = 34f, WIDTH = 24f;

    public FlagFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float progress, float headYaw, float headPitch) {
        ClientEmotes.Frame frame = ClientEmotes.frame(player.getUuid(), tickDelta);
        if (frame == null || !frame.pose().flag || player.isInvisible()) return;
        Pose p = frame.pose();

        // O mastro sempre passa pela mão esquerda.
        float arm = -p.laRoll;
        float handX = 5f + 10f * MathHelper.sin(arm);
        float handY = 2f + 10f * MathHelper.cos(arm);
        float slope = (float) Math.tan(p.flagTilt);
        float rise = (1f - frame.weight()) * 50f;

        VertexConsumer out = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        matrices.push();
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        matrices.translate(0, rise, 0);
        Matrix4f m = matrices.peek().getPositionMatrix();
        Matrix3f n = matrices.peek().getNormalMatrix();

        float topX = handX + (handY - TOP) * slope;
        float baseX = handX + (handY - 24f) * slope;
        // Mastro: duas faces cruzadas, com a cor da faixa de madeira à direita da textura.
        quad(out, m, n, light, topX - 0.6f, TOP, 0, topX + 0.6f, TOP, 0, baseX + 0.6f, 24, 0, baseX - 0.6f, 24, 0,
                0.91f, 0f, 1f, 1f);
        quad(out, m, n, light, topX, TOP, -0.6f, topX, TOP, 0.6f, baseX, 24, 0.6f, baseX, 24, -0.6f,
                0.91f, 0f, 1f, 1f);

        float time = player.age + tickDelta;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                float u0 = (float) c / COLS, u1 = (float) (c + 1) / COLS;
                float v0 = (float) r / ROWS, v1 = (float) (r + 1) / ROWS;
                float[] a = point(u0, v0, handX, handY, slope, time);
                float[] b = point(u1, v0, handX, handY, slope, time);
                float[] d = point(u1, v1, handX, handY, slope, time);
                float[] e = point(u0, v1, handX, handY, slope, time);
                quad(out, m, n, light, a[0], a[1], a[2], b[0], b[1], b[2], d[0], d[1], d[2], e[0], e[1], e[2],
                        u0 * 0.875f, v0, u1 * 0.875f, v1);
            }
        }
        matrices.pop();
    }

    private static float[] point(float u, float v, float handX, float handY, float slope, float time) {
        float y = TOP + v * HEIGHT;
        float x = handX + (handY - y) * slope + (u - 0.5f) * WIDTH;
        // Tremula mais na parte de baixo; fica um pouco atrás do mastro.
        float z = 0.8f + v * 2.2f * MathHelper.sin(time * 0.25f + v * 4f + u * 3f);
        return new float[]{x, y, z};
    }

    private static void quad(VertexConsumer out, Matrix4f m, Matrix3f n, int light,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1) {
        vertex(out, m, n, light, x0, y0, z0, u0, v0);
        vertex(out, m, n, light, x1, y1, z1, u1, v0);
        vertex(out, m, n, light, x2, y2, z2, u1, v1);
        vertex(out, m, n, light, x3, y3, z3, u0, v1);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, Matrix3f n, int light,
                               float x, float y, float z, float u, float v) {
        out.vertex(m, x, y, z).color(255, 255, 255, 255).texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n, 0, -1, 0).next();
    }
}
