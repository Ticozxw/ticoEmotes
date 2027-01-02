package com.tico.emotes.mixin;

import com.tico.emotes.client.EmoteConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleManager.class)
public class ParticleLimitMixin {
    private int ticoemotes$count;

    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void ticoemotes$limit(Particle particle, CallbackInfo ci) {
        int level = EmoteConfig.get().optParticles;
        if (level == 2 || level == 1 && (ticoemotes$count++ & 1) == 0) ci.cancel();
    }
}
