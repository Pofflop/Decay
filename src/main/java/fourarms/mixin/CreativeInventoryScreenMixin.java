package fourarms.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemGroup;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeInventoryScreenMixin extends HandledScreen<ScreenHandler> {
    @Shadow private static int selectedTab;

    private CreativeInventoryScreenMixin(ScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "setSelectedTab", at = @At("TAIL"))
    private void fourarms$placeSlots(ItemGroup group, CallbackInfo ci) {
        if (group != ItemGroup.INVENTORY || this.handler.slots.size() <= 47) return;
        SlotAccessor lowerLeft = (SlotAccessor) this.handler.slots.get(46);
        lowerLeft.fourarms$setX(127);
        lowerLeft.fourarms$setY(20);
        SlotAccessor lowerRight = (SlotAccessor) this.handler.slots.get(47);
        lowerRight.fourarms$setX(17);
        lowerRight.fourarms$setY(20);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void fourarms$slotBoxes(MatrixStack matrices, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        if (selectedTab != ItemGroup.INVENTORY.getIndex()) return;
        for (int slotX : new int[] {127, 17}) {
            int left = this.x + slotX;
            int top = this.y + 20;
            fill(matrices, left - 1, top - 1, left + 17, top + 17, 0xFF373737);
            fill(matrices, left, top, left + 17, top + 17, 0xFFFFFFFF);
            fill(matrices, left, top, left + 16, top + 16, 0xFF8B8B8B);
        }
    }
}
