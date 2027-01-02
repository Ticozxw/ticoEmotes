package com.tico.emotes.mixin;

import com.tico.emotes.client.EmoteConfig;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Deixa de desenhar o que está longe. Jogadores nunca são escondidos. */
@Mixin(EntityRenderDispatcher.class)
public class EntityCullMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void ticoemotes$cull(Entity entity, Frustum frustum, double x, double y, double z,
                                 CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof PlayerEntity) return;
        EmoteConfig cfg = EmoteConfig.get();
        int max = entity instanceof ItemEntity ? cfg.optItems
                : entity instanceof ArmorStandEntity || entity instanceof AbstractDecorationEntity ? cfg.optDecor
                : entity instanceof MobEntity ? cfg.optMobs : 0;
        if (max > 0 && entity.squaredDistanceTo(x, y, z) > (double) max * max) cir.setReturnValue(false);
    }
}
