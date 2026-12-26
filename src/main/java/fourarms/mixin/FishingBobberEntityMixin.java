package fourarms.mixin;

import fourarms.HandState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingBobberEntity.class)
public abstract class FishingBobberEntityMixin {
    /** Without this the bobber vanishes at once, because vanilla only looks for the rod in the upper hands. */
    @Inject(method = "removeIfInvalid", at = @At("HEAD"), cancellable = true)
    private void fourarms$lowerRod(PlayerEntity owner, CallbackInfoReturnable<Boolean> cir) {
        FishingBobberEntity self = (FishingBobberEntity) (Object) this;
        if (!owner.isAlive() || self.squaredDistanceTo(owner) > 1024) return;
        for (int slot = 0; slot < 2; slot++) {
            if (HandState.stack(owner, slot).getItem() == Items.FISHING_ROD) cir.setReturnValue(false);
        }
    }
}
