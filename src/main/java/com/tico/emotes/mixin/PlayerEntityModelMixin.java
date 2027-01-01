package com.tico.emotes.mixin;

import com.tico.emotes.client.ClientEmotes;
import com.tico.emotes.client.Looks;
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
            if (frame == null) {
                ticoemotes$walk(entity, limbAngle, limbDistance, progress);
            } else {
                Pose p = frame.pose();
                float w = frame.weight();
                mix(head, p.headPitch, p.headYaw, p.headRoll, w);
                mix(body, p.lean, p.bodyYaw, p.bodyRoll, w);
                mix(rightArm, p.raPitch, p.raYaw, p.raRoll, w);
                mix(leftArm, p.laPitch, p.laYaw, p.laRoll, w);
                mix(rightLeg, p.rlPitch, 0, p.rlRoll, w);
                mix(leftLeg, p.llPitch, 0, p.llRoll, w);

                ticoemotes$hips();
            }
        }
        hat.copyTransform(head);
        jacket.copyTransform(body);
        leftSleeve.copyTransform(leftArm);
        rightSleeve.copyTransform(rightArm);
        leftPants.copyTransform(leftLeg);
        rightPants.copyTransform(rightLeg);
    }

    /** Inclina o tronco mantendo o quadril no lugar. */
    private void ticoemotes$hips() {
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

    /** Estilos de andar: só visual. Não mexe enquanto ataca, agacha ou monta. */
    private void ticoemotes$walk(T entity, float angle, float distance, float time) {
        int[] look = Looks.of(entity.getUuid());
        if (look == null || look[8] == 0 || sneaking || riding || handSwingProgress > 0
                || entity.isUsingItem() || entity.isSwimming() || entity.isFallFlying()) return;
        float move = Math.min(1f, distance);
        float step = MathHelper.cos(angle * 0.6662f);
        switch (look[8]) {
            case 1 -> { // ninja: inclinado, braços para trás
                body.pitch = 0.45f * move;
                rightArm.pitch = MathHelper.lerp(move, rightArm.pitch, 1.4f);
                leftArm.pitch = MathHelper.lerp(move, leftArm.pitch, 1.4f);
                ticoemotes$hips();
            }
            case 2 -> { // zumbi: braços esticados
                rightArm.pitch = -1.5f + 0.1f * MathHelper.sin(time * 0.1f);
                leftArm.pitch = -1.5f - 0.1f * MathHelper.sin(time * 0.1f);
                head.roll = 0.25f;
            }
            case 3 -> { // robô: movimentos em degraus
                float q = Math.round(step * 2f) / 2f;
                rightArm.pitch = -q * move;
                leftArm.pitch = q * move;
                rightLeg.pitch = q * move;
                leftLeg.pitch = -q * move;
                rightArm.roll = 0;
                leftArm.roll = 0;
            }
            case 4 -> { // gingado
                body.roll = 0.18f * step * move;
                head.roll = -0.15f * step * move;
                rightArm.roll += 0.5f * move;
                leftArm.roll -= 0.5f * move;
                ticoemotes$hips();
            }
            default -> { // herói: peito aberto, mãos na cintura quando parado
                rightArm.roll = 0.35f;
                leftArm.roll = -0.35f;
                head.pitch -= 0.08f;
            }
        }
    }

    private static void mix(ModelPart part, float pitch, float yaw, float roll, float w) {
        part.pitch = MathHelper.lerp(w, part.pitch, pitch);
        part.yaw = MathHelper.lerp(w, part.yaw, yaw);
        part.roll = MathHelper.lerp(w, part.roll, roll);
    }
}
