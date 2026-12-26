package fourarms.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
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
        arm(matrices, consumers, light, player, 0, limbAngle, limbDistance, tickDelta, animationProgress, headPitch);
        arm(matrices, consumers, light, player, 1, limbAngle, limbDistance, tickDelta, animationProgress, headPitch);
    }

    private void arm(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                     AbstractClientPlayerEntity player, int slot, float limbAngle, float limbDistance,
                     float tickDelta, float time, float headPitch) {
        PlayerEntityModel<AbstractClientPlayerEntity> model = getContextModel();
        boolean left = slot == 0;
        ArmParts parts = ArmParts.get(left, "slim".equals(player.getModel()));
        ArmAngles pose = ArmAngles.lower(player, slot, tickDelta, limbAngle, limbDistance, time, headPitch, model.riding);

        // Same numbers as the Blockbench example: 5 pixels below the upper arm, 20 degrees out.
        float pivotY = model.sneaking ? 6.6F : 4F;
        // A punch puts the shoulder into it.
        float pivotZ = (model.sneaking ? 2.4F : 0F) - pose.reach * 1.5F;
        for (ModelPart part : new ModelPart[] {parts.arm, parts.sleeve}) {
            part.setPivot(left ? 4 : -4, pivotY, pivotZ);
            part.pitch = pose.pitch;
            part.yaw = pose.yaw;
            part.roll = pose.roll;
        }

        // Invisible players still show what they hold and wear, like vanilla.
        if (!player.isInvisible()) {
            VertexConsumer skin = consumers.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTexture()));
            int overlay = LivingEntityRenderer.getOverlay(player, 0);
            parts.arm.render(matrices, skin, light, overlay);
            if ((left ? model.leftSleeve : model.rightSleeve).visible) {
                parts.sleeve.render(matrices, skin, light, overlay);
            }
        }

        armor(matrices, consumers, light, player, left, parts.width, parts.arm);

        matrices.push();
        parts.arm.rotate(matrices);
        ArmParts.item(matrices, consumers, light, player, slot);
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
        guard.yaw = arm.yaw;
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
