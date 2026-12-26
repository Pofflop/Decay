package fourarms.client;

import fourarms.HandState;
import fourarms.HandSwap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3f;

/** The lower arm model and the item in its hand, shared by first and third person. */
final class ArmParts {
    final ModelPart arm;
    final ModelPart sleeve;
    final int width;

    private static final ArmParts[] CACHE = new ArmParts[4];

    static ArmParts get(boolean left, boolean slim) {
        int index = (left ? 1 : 0) + (slim ? 2 : 0);
        if (CACHE[index] == null) CACHE[index] = new ArmParts(left, slim ? 3 : 4);
        return CACHE[index];
    }

    private ArmParts(boolean left, int width) {
        this.width = width;
        float x = left ? 0 : -width;
        arm = new ModelPart(64, 64, left ? 32 : 40, left ? 48 : 16);
        arm.addCuboid(x, 0, -2, width, 12, 4, 0);
        sleeve = new ModelPart(64, 64, left ? 48 : 40, left ? 48 : 32);
        sleeve.addCuboid(x, 0, -2, width, 12, 4, 0.25F);
    }

    /** matrices must be at the shoulder, already turned the way the arm points. */
    static void item(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                     AbstractClientPlayerEntity player, int slot) {
        ItemStack stack = HandState.stack(player, slot);
        if (stack.isEmpty()) return;
        boolean left = slot == 0;
        HandState.Visual visual = HandState.of(player).visuals[slot];
        matrices.push();
        matrices.translate((left ? 1 : -1) / 16.0, 2 / 16.0, 0);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-90));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(180));
        matrices.translate((left ? -1 : 1) / 16.0, 0.125, -0.625);
        // So a drawn bow looks drawn and a raised shield looks raised.
        int useLeft = stack.getMaxUseTime() - (player.age - visual.useStart);
        HandSwap.pretendUsing(player, slot, visual.using ? stack : null, useLeft,
                () -> MinecraftClient.getInstance().getHeldItemRenderer().renderItem(player, stack,
                        left ? ModelTransformation.Mode.THIRD_PERSON_LEFT_HAND
                                : ModelTransformation.Mode.THIRD_PERSON_RIGHT_HAND,
                        left, matrices, consumers, light));
        matrices.pop();
    }
}
