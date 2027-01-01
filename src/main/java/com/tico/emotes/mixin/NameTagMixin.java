package com.tico.emotes.mixin;

import com.tico.emotes.client.CustomText;
import com.tico.emotes.client.FontStyle;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nickname com fonte própria. Com a fonte do Minecraft selecionada, o jogo desenha como sempre. */
@Mixin(EntityRenderer.class)
public class NameTagMixin<T extends Entity> {
    @Shadow @Final protected EntityRenderDispatcher dispatcher;

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void ticoemotes$name(T entity, Text text, MatrixStack matrices, VertexConsumerProvider consumers,
                                 int light, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity) || entity.isSneaky() || dispatcher.getSquaredDistanceToCamera(entity) > 4096) return;
        FontStyle style = FontStyle.of(FontStyle.NICK);
        CustomText.Image image = CustomText.worldImage(text.getString(), style);
        if (image == null) return;
        ci.cancel();
        matrices.push();
        matrices.translate(0, entity.getNameLabelHeight(), 0);
        matrices.multiply(dispatcher.getRotation());
        float k = 0.025f * style.size / 4f;
        matrices.scale(-k, -k, k);
        Matrix4f m = matrices.peek().getPositionMatrix();
        VertexConsumer out = consumers.getBuffer(RenderLayer.getText(style.outline ? image.outline() : image.fill()));
        float w = image.width(), h = image.height(), x = -w / 2;
        int alpha = (int) (style.alpha * 255);
        // Com contorno, a camada de contorno vai primeiro e o preenchimento por cima.
        if (style.outline) {
            ticoemotes$quad(out, m, x, w, h, style.outlineColor, style.outlineColor, alpha, 0, light);
            out = consumers.getBuffer(RenderLayer.getText(image.fill()));
        }
        ticoemotes$quad(out, m, x, w, h, CustomText.color(style, 0), CustomText.color(style, 1), alpha, -0.1f, light);
        matrices.pop();
    }

    private static void ticoemotes$quad(VertexConsumer out, Matrix4f m, float x, float w, float h,
                                        int left, int right, int a, float z, int light) {
        out.vertex(m, x, 0, z).color(left >> 16 & 255, left >> 8 & 255, left & 255, a).texture(0, 0).light(light).next();
        out.vertex(m, x, h, z).color(left >> 16 & 255, left >> 8 & 255, left & 255, a).texture(0, 1).light(light).next();
        out.vertex(m, x + w, h, z).color(right >> 16 & 255, right >> 8 & 255, right & 255, a).texture(1, 1).light(light).next();
        out.vertex(m, x + w, 0, z).color(right >> 16 & 255, right >> 8 & 255, right & 255, a).texture(1, 0).light(light).next();
    }
}
