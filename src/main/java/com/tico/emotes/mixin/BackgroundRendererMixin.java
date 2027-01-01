package com.tico.emotes.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tico.emotes.client.Sky;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pinta o horizonte e a névoa na cor do céu escolhido. */
@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
    @Shadow private static float red;
    @Shadow private static float green;
    @Shadow private static float blue;

    @Inject(method = "render", at = @At("TAIL"))
    private static void ticoemotes$color(Camera camera, float tickDelta, ClientWorld world, int viewDistance,
                                         float skyDarkness, CallbackInfo ci) {
        Sky sky = Sky.current();
        if (sky == Sky.NORMAL || world.getRegistryKey() != World.OVERWORLD
                || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        red = (sky.horizon >> 16 & 255) / 255f;
        green = (sky.horizon >> 8 & 255) / 255f;
        blue = (sky.horizon & 255) / 255f;
        RenderSystem.clearColor(red, green, blue, 0f);
    }

    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void ticoemotes$fog(Camera camera, BackgroundRenderer.FogType type, float viewDistance,
                                       boolean thickFog, float tickDelta, CallbackInfo ci) {
        if (Sky.current() != Sky.SILENT_HILL || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        if (camera.getFocusedEntity().getWorld().getRegistryKey() != World.OVERWORLD) return;
        RenderSystem.setShaderFogStart(1f);
        RenderSystem.setShaderFogEnd(22f);
    }
}
