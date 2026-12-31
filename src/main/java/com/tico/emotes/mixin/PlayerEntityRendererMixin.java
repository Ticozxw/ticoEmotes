package com.tico.emotes.mixin;

import com.tico.emotes.client.ClientEmotes;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V",
            at = @At("TAIL"))
    private void ticoemotes$move(AbstractClientPlayerEntity player, MatrixStack matrices, float progress,
                                 float bodyYaw, float tickDelta, CallbackInfo ci) {
        ClientEmotes.Frame frame = ClientEmotes.frame(player.getUuid(), tickDelta);
        if (frame == null) return;
        float w = frame.weight();
        matrices.translate(frame.pose().x * w, frame.pose().y * w, 0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(frame.pose().spin * w));
    }
}
