package com.tico.emotes.mixin;

import com.tico.emotes.client.EmoteConfig;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Baús, placas e afins distantes não são desenhados. */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityCullMixin {
    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"), cancellable = true)
    private void ticoemotes$cull(BlockEntity block, float tickDelta, MatrixStack matrices,
                                 VertexConsumerProvider consumers, CallbackInfo ci) {
        int max = EmoteConfig.get().optBlocks;
        if (max > 0 && block.getPos().getSquaredDistance(
                MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) > (double) max * max) {
            ci.cancel();
        }
    }
}
