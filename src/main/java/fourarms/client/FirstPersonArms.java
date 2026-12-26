package fourarms.client;

import fourarms.HandState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.PlayerModelPart;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3f;

/** The lower arms as you see them yourself. A hand only shows while it holds something or is punching. */
public final class FirstPersonArms {
    private static final float PI = (float) Math.PI;

    public static void render(float tickDelta, MatrixStack matrices, VertexConsumerProvider.Immediate consumers,
                              ClientPlayerEntity player, int light) {
        for (int slot = 0; slot < 2; slot++) {
            arm(tickDelta, matrices, consumers, player, light, slot);
        }
        consumers.draw();
    }

    private static void arm(float tickDelta, MatrixStack matrices, VertexConsumerProvider consumers,
                            ClientPlayerEntity player, int light, int slot) {
        ItemStack stack = HandState.stack(player, slot);
        HandState.Visual visual = HandState.of(player).visuals[slot];
        float f = ArmAngles.swing(player, slot, tickDelta);
        if (stack.isEmpty() && f < 0) return;

        boolean left = slot == 0;
        int side = left ? -1 : 1;
        // Where the fist is, in blocks from the eye.
        float x = side * 0.48F;
        float y = -0.5F;
        float z = -0.95F;
        float turn = 10;
        float tilt = 110;

        if (visual.using) {
            float used = player.age - visual.useStart + tickDelta;
            float raise = MathHelper.clamp(used / 5F, 0, 1);
            UseAction action = stack.getUseAction();
            float tx = side * 0.3F;
            float ty = -0.32F;
            float tz = -0.9F;
            if (action == UseAction.EAT || action == UseAction.DRINK) {
                tx = side * 0.14F;
                ty = -0.3F + Math.abs(MathHelper.cos(used * PI / 4)) * 0.05F;
                tz = -0.75F;
                turn = 35;
                tilt = 130;
            } else if (action == UseAction.BLOCK) {
                tx = side * 0.34F;
                ty = -0.36F;
                tz = -0.85F;
                turn = 30;
            }
            x = MathHelper.lerp(raise, x, tx);
            y = MathHelper.lerp(raise, y, ty);
            z = MathHelper.lerp(raise, z, tz);
        }

        if (f >= 0) {
            float reach = MathHelper.sin(MathHelper.sqrt(f) * PI);
            x = MathHelper.lerp(reach, x, side * 0.12F);
            y += reach * 0.24F + MathHelper.sin(f * PI) * 0.05F;
            z -= reach * 0.45F;
            turn += reach * 18;
        }

        ArmParts parts = ArmParts.get(left, "slim".equals(player.getModel()));
        matrices.push();
        matrices.translate(x, y, z);
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(side * turn));
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(tilt));
        // Models are built upside down compared to the world.
        matrices.scale(-1, -1, 1);
        // Move from the fist back to the shoulder.
        matrices.translate(0, -12 / 16.0, 0);

        if (!player.isInvisible()) {
            VertexConsumer skin = consumers.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTexture()));
            matrices.push();
            matrices.translate((left ? -parts.width : parts.width) / 32.0, 0, 0);
            parts.arm.pitch = parts.arm.yaw = parts.arm.roll = 0;
            parts.arm.setPivot(0, 0, 0);
            parts.arm.render(matrices, skin, light, OverlayTexture.DEFAULT_UV);
            if (player.isPartVisible(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE)) {
                parts.sleeve.pitch = parts.sleeve.yaw = parts.sleeve.roll = 0;
                parts.sleeve.setPivot(0, 0, 0);
                parts.sleeve.render(matrices, skin, light, OverlayTexture.DEFAULT_UV);
            }
            matrices.pop();
        }
        ArmParts.item(matrices, consumers, light, player, slot);
        matrices.pop();
    }
}
