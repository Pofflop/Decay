package fourarms.client;

import fourarms.HandState;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;

/** How the arms are angled in third person. */
public final class ArmAngles {
    private static final float PI = (float) Math.PI;
    public static final int SWING_TICKS = 6;

    public float pitch;
    public float yaw;
    public float roll;
    /** 0 at rest, 1 at the far end of a punch. */
    public float reach;

    /** 0 to 1 through a punch, or -1 if this hand isn't punching. */
    public static float swing(AbstractClientPlayerEntity player, int slot, float tickDelta) {
        float t = (player.age - HandState.of(player).visuals[slot].swingStart + tickDelta) / SWING_TICKS;
        return t >= 0 && t < 1 ? t : -1;
    }

    public static ArmAngles lower(AbstractClientPlayerEntity player, int slot, float tickDelta, float limbAngle,
                                float limbDistance, float time, float headPitch, boolean riding) {
        boolean left = slot == 0;
        // Which way is "towards the chest" for this arm's yaw.
        float inward = left ? 1 : -1;
        HandState.Visual visual = HandState.of(player).visuals[slot];
        ItemStack stack = HandState.stack(player, slot);
        ArmAngles pose = new ArmAngles();

        // Idle breathing, and a walk swing out of step with the upper arm above.
        pose.roll = -inward * (float) Math.toRadians(20) - inward * (MathHelper.cos(time * 0.09F) * 0.04F + 0.04F);
        pose.pitch = MathHelper.sin(time * 0.067F) * 0.04F
                + MathHelper.cos(limbAngle * 0.6662F + (left ? PI : 0)) * limbDistance * 0.6F;
        if (!stack.isEmpty()) pose.pitch = pose.pitch * 0.5F - 0.3F;
        if (riding) pose.pitch = -0.65F;

        if (visual.using) {
            float used = player.age - visual.useStart + tickDelta;
            float raise = MathHelper.clamp(used / 4F, 0, 1);
            UseAction action = stack.getUseAction();
            float pitch = pose.pitch;
            float yaw = 0;
            float roll = pose.roll * 0.3F;
            if (action == UseAction.BLOCK) {
                pitch = -0.95F;
                yaw = inward * 0.55F;
            } else if (action == UseAction.EAT || action == UseAction.DRINK) {
                pitch = -1.55F + MathHelper.sin(used * PI / 2) * 0.09F;
                yaw = inward * 0.65F;
            } else if (action == UseAction.BOW || action == UseAction.CROSSBOW) {
                pitch = -1.45F + (float) Math.toRadians(headPitch);
                yaw = inward * 0.15F;
                roll = 0;
            } else if (action == UseAction.SPEAR) {
                pitch = -PI + 0.3F;
            }
            pose.pitch = MathHelper.lerp(raise, pose.pitch, pitch);
            pose.yaw = MathHelper.lerp(raise, 0, yaw);
            pose.roll = MathHelper.lerp(raise, pose.roll, roll);
        }

        float f = swing(player, slot, tickDelta);
        if (f >= 0) {
            float eased = 1 - (1 - f) * (1 - f) * (1 - f) * (1 - f);
            float arc = MathHelper.sin(f * PI);
            pose.reach = MathHelper.sin(MathHelper.sqrt(f) * PI);
            pose.pitch -= MathHelper.sin(eased * PI) * 1.2F + arc * 0.55F;
            pose.yaw += inward * pose.reach * 0.35F;
            // Fold the arm in while it travels, so the fist goes forwards and not out sideways.
            pose.roll *= 1 - arc * 0.85F;
        }
        return pose;
    }

    /** The upper arms stick out at 45 degrees, but come in to punch, aim and block. */
    public static void spreadUpper(BipedEntityModel<?> model, LivingEntity entity, float swingProgress) {
        float left = 1;
        float right = 1;
        if (aims(model.leftArmPose) || aims(model.rightArmPose)) left = right = 0.1F;
        if (model.leftArmPose == BipedEntityModel.ArmPose.THROW_SPEAR) left = 0.1F;
        if (model.rightArmPose == BipedEntityModel.ArmPose.THROW_SPEAR) right = 0.1F;
        if (model.leftArmPose == BipedEntityModel.ArmPose.BLOCK) left = 0.25F;
        if (model.rightArmPose == BipedEntityModel.ArmPose.BLOCK) right = 0.25F;
        if (swingProgress > 0) {
            Arm main = entity.getMainArm();
            Arm swinging = entity.preferredHand == Hand.OFF_HAND ? main.getOpposite() : main;
            float tuck = 1 - 0.85F * MathHelper.sin(MathHelper.sqrt(swingProgress) * PI);
            if (swinging == Arm.LEFT) left *= tuck;
            else right *= tuck;
        }
        float spread = (float) Math.toRadians(45);
        model.rightArm.roll += spread * right;
        model.leftArm.roll -= spread * left;
    }

    private static boolean aims(BipedEntityModel.ArmPose pose) {
        return pose == BipedEntityModel.ArmPose.BOW_AND_ARROW || pose == BipedEntityModel.ArmPose.CROSSBOW_CHARGE
                || pose == BipedEntityModel.ArmPose.CROSSBOW_HOLD;
    }
}
