package com.tico.emotes.mixin;

import com.tico.emotes.client.Sky;
import com.tico.emotes.client.SkyRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.client.render.LightmapTextureManager;
import com.tico.emotes.client.EmoteConfig;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    private static boolean ticoemotes$custom() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.world != null && client.world.getRegistryKey() == World.OVERWORLD && Sky.current() != Sky.NORMAL;
    }

    @Inject(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
            at = @At("HEAD"), cancellable = true)
    private void ticoemotes$sky(MatrixStack matrices, Matrix4f projection, float tickDelta, Camera camera,
                                boolean thickFog, Runnable fogCallback, CallbackInfo ci) {
        if (!ticoemotes$custom() || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        SkyRenderer.render(matrices, Sky.current());
        ci.cancel();
    }

    @Inject(method = "renderClouds(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FDDD)V",
            at = @At("HEAD"), cancellable = true)
    private void ticoemotes$clouds(MatrixStack matrices, Matrix4f projection, float tickDelta,
                                   double x, double y, double z, CallbackInfo ci) {
        if (ticoemotes$custom()) ci.cancel();
    }

    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
    private void ticoemotes$weather(LightmapTextureManager manager, float tickDelta,
                                    double x, double y, double z, CallbackInfo ci) {
        if (EmoteConfig.get().optWeather) ci.cancel();
    }
}
