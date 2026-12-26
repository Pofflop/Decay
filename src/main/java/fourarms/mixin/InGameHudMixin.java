package fourarms.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fourarms.ExtraHands;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin extends DrawableHelper {
    @Inject(method = "renderHotbar", at = @At("TAIL"))
    private void fourarms$sideSlots(float tickDelta, MatrixStack matrices, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(client.getCameraEntity() instanceof PlayerEntity)) return;
        ExtraHands hands = (ExtraHands) client.getCameraEntity();
        int middle = client.getWindow().getScaledWidth() / 2;
        int top = client.getWindow().getScaledHeight() - 22;
        // Hotbar is 91 each side of the middle; leave two 20 pixel slots of space.
        int[] lefts = {middle - 91 - 40 - 22, middle + 91 + 40};
        for (int i = 0; i < 2; i++) {
            int x = lefts[i];
            fill(matrices, x, top, x + 22, top + 22, 0xC0000000);
            fill(matrices, x + 1, top + 1, x + 21, top + 21, 0xC08B8B8B);
        }
        RenderSystem.enableRescaleNormal();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int i = 0; i < 2; i++) {
            ItemStack stack = hands.fourarms$getExtra().getStack(i);
            if (stack.isEmpty()) continue;
            client.getItemRenderer().renderInGuiWithOverrides(stack, lefts[i] + 3, top + 3);
            client.getItemRenderer().renderGuiItemOverlay(client.textRenderer, stack, lefts[i] + 3, top + 3);
        }
        RenderSystem.disableRescaleNormal();
        RenderSystem.disableBlend();
    }
}
