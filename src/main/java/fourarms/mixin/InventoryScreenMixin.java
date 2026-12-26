package fourarms.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> {
    private InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void fourarms$slotBoxes(MatrixStack matrices, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        for (int slotX : new int[] {59, 26}) {
            int left = this.x + slotX;
            int top = this.y + 62;
            fill(matrices, left - 1, top - 1, left + 17, top + 17, 0xFF373737);
            fill(matrices, left, top, left + 17, top + 17, 0xFFFFFFFF);
            fill(matrices, left, top, left + 16, top + 16, 0xFF8B8B8B);
        }
    }
}
