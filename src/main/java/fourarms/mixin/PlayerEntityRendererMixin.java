package fourarms.mixin;

import fourarms.client.FirstPersonFlag;
import fourarms.client.LowerArmsFeature;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin
        extends LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private PlayerEntityRendererMixin(EntityRenderDispatcher dispatcher,
                                      PlayerEntityModel<AbstractClientPlayerEntity> model, float shadow) {
        super(dispatcher, model, shadow);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/render/entity/EntityRenderDispatcher;Z)V", at = @At("TAIL"))
    private void fourarms$addArms(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
        this.addFeature(new LowerArmsFeature(this));
    }

    @Inject(method = "renderArm", at = @At("HEAD"))
    private void fourarms$start(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                                AbstractClientPlayerEntity player, ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        FirstPersonFlag.drawingArm = true;
    }

    @Inject(method = "renderArm", at = @At("RETURN"))
    private void fourarms$end(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                              AbstractClientPlayerEntity player, ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        FirstPersonFlag.drawingArm = false;
    }
}
