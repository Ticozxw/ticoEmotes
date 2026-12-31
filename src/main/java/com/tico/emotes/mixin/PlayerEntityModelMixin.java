package com.tico.emotes.mixin;

import com.tico.emotes.client.ClientEmotes;
import com.tico.emotes.client.Pose;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;
    @Shadow @Final public ModelPart leftPants;
    @Shadow @Final public ModelPart rightPants;
    @Shadow @Final public ModelPart jacket;

    private PlayerEntityModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ticoemotes$dance(T entity, float limbAngle, float limbDistance, float progress,
                                  float headYaw, float headPitch, CallbackInfo ci) {
        // O modelo é compartilhado: restaura o que o jogo vanilla não restaura sozinho.
        body.pivotX = 0;
        body.pivotZ = 0;
        body.roll = 0;
        head.pivotX = 0;
        head.pivotZ = 0;
        head.roll = 0;

        if (entity instanceof PlayerEntity) {
            ClientEmotes.Frame frame = ClientEmotes.frame(entity.getUuid(), progress - entity.age);
            if (frame != null) {
                Pose p = frame.pose();
                float w = frame.weight();
                mix(head, p.headPitch, p.headYaw, p.headRoll, w);
                mix(body, p.lean, p.bodyYaw, p.bodyRoll, w);
                mix(rightArm, p.raPitch, p.raYaw, p.raRoll, w);
                mix(leftArm, p.laPitch, p.laYaw, p.laRoll, w);
                mix(rightLeg, p.rlPitch, 0, p.rlRoll, w);
                mix(leftLeg, p.llPitch, 0, p.llRoll, w);

                // Inclina o tronco mantendo o quadril no lugar.
                float dz = -12f * MathHelper.sin(body.pitch);
                float dy = 12f * (1f - MathHelper.cos(body.pitch));
                float dx = 12f * MathHelper.sin(body.roll);
                body.pivotZ = dz;
                body.pivotX = dx;
                body.pivotY += dy;
                head.pivotZ = dz;
                head.pivotX = dx;
                head.pivotY += dy;
                rightArm.pivotZ += dz;
                leftArm.pivotZ += dz;
                rightArm.pivotX += dx;
                leftArm.pivotX += dx;
                rightArm.pivotY += dy;
                leftArm.pivotY += dy;
            }
        }
        hat.copyTransform(head);
        jacket.copyTransform(body);
        leftSleeve.copyTransform(leftArm);
        rightSleeve.copyTransform(rightArm);
        leftPants.copyTransform(leftLeg);
        rightPants.copyTransform(rightLeg);
    }

    private static void mix(ModelPart part, float pitch, float yaw, float roll, float w) {
        part.pitch = MathHelper.lerp(w, part.pitch, pitch);
        part.yaw = MathHelper.lerp(w, part.yaw, yaw);
        part.roll = MathHelper.lerp(w, part.roll, roll);
    }
}
