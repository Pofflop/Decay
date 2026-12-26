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
        int top = client.getWindow().getScaledHeight() - 24;
        // Hotbar is 91 each side of the middle; leave two 20 pixel slots of space.
        int[] lefts = {middle - 91 - 40 - 24, middle + 91 + 40};
        for (int i = 0; i < 2; i++) {
            int x = lefts[i];
            // Black outline with cut corners.
            fill(matrices, x + 1, top, x + 23, top + 24, 0xFF000000);
            fill(matrices, x, top + 1, x + 24, top + 23, 0xFF000000);
            // Dark frame: shadow, highlight, body.
            fill(matrices, x + 1, top + 1, x + 23, top + 23, 0xFF262626);
            fill(matrices, x + 1, top + 1, x + 22, top + 22, 0xFF7A7A7A);
            fill(matrices, x + 2, top + 2, x + 22, top + 22, 0xFF4A4A4A);
            // Vanilla inventory slot.
            fill(matrices, x + 3, top + 3, x + 20, top + 20, 0xFF373737);
            fill(matrices, x + 4, top + 4, x + 21, top + 21, 0xFFFFFFFF);
            fill(matrices, x + 4, top + 4, x + 20, top + 20, 0xFF8B8B8B);
            fill(matrices, x + 20, top + 3, x + 21, top + 4, 0xFF8B8B8B);
            fill(matrices, x + 3, top + 20, x + 4, top + 21, 0xFF8B8B8B);
        }
        RenderSystem.enableRescaleNormal();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int i = 0; i < 2; i++) {
            ItemStack stack = hands.fourarms$getExtra().getStack(i);
            if (stack.isEmpty()) continue;
            client.getItemRenderer().renderInGuiWithOverrides(stack, lefts[i] + 4, top + 4);
            client.getItemRenderer().renderGuiItemOverlay(client.textRenderer, stack, lefts[i] + 4, top + 4);
        }
        RenderSystem.disableRescaleNormal();
        RenderSystem.disableBlend();
    }
}
