package fourarms.client;

import fourarms.ExtraHands;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.Vector3f;
import net.minecraft.item.ItemStack;

public class LowerArmsFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public LowerArmsFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (player.isInvisible()) return;
        arm(matrices, consumers, light, player, true);
        arm(matrices, consumers, light, player, false);
    }

    private void arm(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                     AbstractClientPlayerEntity player, boolean left) {
        PlayerEntityModel<AbstractClientPlayerEntity> model = getContextModel();
        int width = "slim".equals(player.getModel()) ? 3 : 4;
        float x = left ? 0 : -width;

        ModelPart arm = new ModelPart(64, 64, left ? 32 : 40, left ? 48 : 16);
        arm.addCuboid(x, 0, -2, width, 12, 4, 0);
        ModelPart sleeve = new ModelPart(64, 64, left ? 48 : 40, left ? 48 : 32);
        sleeve.addCuboid(x, 0, -2, width, 12, 4, 0.25F);

        // Same numbers as the Blockbench example: 5 pixels below the upper arm, 20 degrees out.
        float pivotY = model.sneaking ? 7.6F : 5F;
        float pivotZ = model.sneaking ? 2.4F : 0F;
        float pitch = (left ? model.leftArm.pitch : model.rightArm.pitch) * 0.75F;
        float roll = (float) Math.toRadians(left ? -20 : 20);
        for (ModelPart part : new ModelPart[] {arm, sleeve}) {
            part.setPivot(left ? 4 : -4, pivotY, pivotZ);
            part.pitch = pitch;
            part.roll = roll;
        }

        VertexConsumer skin = consumers.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTexture()));
        int overlay = LivingEntityRenderer.getOverlay(player, 0);
        arm.render(matrices, skin, light, overlay);
        if ((left ? model.leftSleeve : model.rightSleeve).visible) sleeve.render(matrices, skin, light, overlay);

        ItemStack stack = ((ExtraHands) player).fourarms$getExtra().getStack(left ? 0 : 1);
        if (stack.isEmpty()) return;
        matrices.push();
        arm.rotate(matrices);
        matrices.translate((left ? 1 : -1) / 16.0, 2 / 16.0, 0);
        matrices.multiply(Vector3f.POSITIVE_X.getDegreesQuaternion(-90));
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(180));
        matrices.translate((left ? -1 : 1) / 16.0, 0.125, -0.625);
        MinecraftClient.getInstance().getHeldItemRenderer().renderItem(player, stack,
                left ? ModelTransformation.Mode.THIRD_PERSON_LEFT_HAND : ModelTransformation.Mode.THIRD_PERSON_RIGHT_HAND,
                left, matrices, consumers, light);
        matrices.pop();
    }
}
