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
import net.minecraft.util.math.Vec3f;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.DyeableArmorItem;
import net.minecraft.util.Identifier;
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
        float pivotY = model.sneaking ? 6.6F : 4F;
        float pivotZ = model.sneaking ? 2.4F : 0F;
        float pitch = (left ? model.leftArm.pitch : model.rightArm.pitch) * 0.75F
                - Swings.amount(player.getEntityId(), left ? 0 : 1) * 1.6F;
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

        armor(matrices, consumers, light, player, left, width, arm);

        ItemStack stack = ((ExtraHands) player).fourarms$getExtra().getStack(left ? 0 : 1);
        if (stack.isEmpty()) return;
        matrices.push();
        arm.rotate(matrices);
        matrices.translate((left ? 1 : -1) / 16.0, 2 / 16.0, 0);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-90));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(180));
        matrices.translate((left ? -1 : 1) / 16.0, 0.125, -0.625);
        MinecraftClient.getInstance().getHeldItemRenderer().renderItem(player, stack,
                left ? ModelTransformation.Mode.THIRD_PERSON_LEFT_HAND : ModelTransformation.Mode.THIRD_PERSON_RIGHT_HAND,
                left, matrices, consumers, light);
        matrices.pop();
    }

    /** The chestplate's shoulder guard, using the same texture area and size as vanilla. */
    private void armor(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                       AbstractClientPlayerEntity player, boolean left, int width, ModelPart arm) {
        ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ArmorItem)) return;
        ArmorItem item = (ArmorItem) chest.getItem();

        ModelPart guard = new ModelPart(64, 32, 40, 16);
        guard.mirror = left;
        float x = left ? (width - 4) / 2F : -width - (4 - width) / 2F;
        guard.addCuboid(x, 0, -2, 4, 12, 4, 1F);
        guard.setPivot(arm.pivotX, arm.pivotY, arm.pivotZ);
        guard.pitch = arm.pitch;
        guard.roll = arm.roll;

        String base = "textures/models/armor/" + item.getMaterial().getName() + "_layer_1";
        float r = 1, g = 1, b = 1;
        if (item instanceof DyeableArmorItem) {
            int color = ((DyeableArmorItem) item).getColor(chest);
            r = (color >> 16 & 255) / 255F;
            g = (color >> 8 & 255) / 255F;
            b = (color & 255) / 255F;
        }
        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getArmorCutoutNoCull(new Identifier(base + ".png")));
        guard.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV, r, g, b, 1);
        if (item instanceof DyeableArmorItem) {
            buffer = consumers.getBuffer(RenderLayer.getArmorCutoutNoCull(new Identifier(base + "_overlay.png")));
            guard.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV, 1, 1, 1, 1);
        }
        if (chest.hasGlint()) {
            buffer = consumers.getBuffer(RenderLayer.getArmorEntityGlint());
            guard.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV, 1, 1, 1, 1);
        }
    }
}
