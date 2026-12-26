package fourarms.mixin;

import fourarms.client.FirstPersonFlag;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;

    private PlayerEntityModelMixin() {
        super(0);
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void fourarms$upperArms(LivingEntity entity, float limbAngle, float limbDistance, float animationProgress,
                                    float headYaw, float headPitch, CallbackInfo ci) {
        if (FirstPersonFlag.drawingArm || !(entity instanceof AbstractClientPlayerEntity)) return;
        float sneak = this.sneaking ? 3.2F : 0F;
        // Pivots chosen so the top inner corner sits where it does in the Blockbench example.
        this.rightArm.pivotX = -6.12F;
        this.rightArm.pivotY = 0.71F + sneak;
        this.rightArm.roll += (float) Math.toRadians(45);
        this.leftArm.pivotX = 6.12F;
        this.leftArm.pivotY = 0.71F + sneak;
        this.leftArm.roll -= (float) Math.toRadians(45);
        fourarms$copy(this.leftArm, this.leftSleeve);
        fourarms$copy(this.rightArm, this.rightSleeve);
    }

    @Unique
    private static void fourarms$copy(ModelPart from, ModelPart to) {
        to.pivotX = from.pivotX;
        to.pivotY = from.pivotY;
        to.pivotZ = from.pivotZ;
        to.pitch = from.pitch;
        to.yaw = from.yaw;
        to.roll = from.roll;
    }
}
