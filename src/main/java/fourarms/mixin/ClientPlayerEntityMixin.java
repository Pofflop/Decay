package fourarms.mixin;

import fourarms.HandState;
import fourarms.HandSwap;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The local player keeps its own "using an item" flag, so the swap has to be taught to it as well. */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Inject(method = "isUsingItem", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapUsing(CallbackInfoReturnable<Boolean> cir) {
        HandSwap swap = HandState.of((PlayerEntity) (Object) this).swap;
        if (swap != null) cir.setReturnValue(swap.using != null);
    }

    @Inject(method = "setCurrentHand", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapStart(Hand hand, CallbackInfo ci) {
        HandSwap swap = HandState.of((PlayerEntity) (Object) this).swap;
        if (swap == null) return;
        swap.startUsing(((PlayerEntity) (Object) this).getStackInHand(hand));
        ci.cancel();
    }

    @Inject(method = "clearActiveItem", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapStop(CallbackInfo ci) {
        HandSwap swap = HandState.of((PlayerEntity) (Object) this).swap;
        if (swap == null) return;
        swap.stopUsing();
        ci.cancel();
    }

    /** Eating, blocking or drawing with a lower hand slows you down and stops sprinting, as in vanilla. */
    @Redirect(method = "tickMovement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private boolean fourarms$slowDown(ClientPlayerEntity player) {
        HandState state = HandState.of(player);
        return player.isUsingItem() || state.visuals[0].using || state.visuals[1].using;
    }
}
