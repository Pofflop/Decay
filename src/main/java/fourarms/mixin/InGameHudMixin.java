package fourarms.mixin;

import fourarms.client.ArmHud;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void fourarms$sideSlots(float tickDelta, MatrixStack matrices, CallbackInfo ci) {
        ArmHud.slots(tickDelta, matrices);
    }

    @Inject(method = "renderCrosshair", at = @At("TAIL"))
    private void fourarms$crosshairBars(MatrixStack matrices, CallbackInfo ci) {
        ArmHud.crosshair(matrices);
    }
}
