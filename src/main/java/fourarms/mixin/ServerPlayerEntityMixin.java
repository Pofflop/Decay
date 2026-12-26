package fourarms.mixin;

import fourarms.ExtraHands;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {
    @Inject(method = "copyFrom", at = @At("HEAD"))
    private void fourarms$putBack(ServerPlayerEntity old, boolean alive, CallbackInfo ci) {
        ((ExtraHands) old).fourarms$setActive(-1);
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void fourarms$copy(ServerPlayerEntity old, boolean alive, CallbackInfo ci) {
        for (int i = 0; i < 2; i++) {
            ((ExtraHands) this).fourarms$getExtra()
                    .setStack(i, ((ExtraHands) old).fourarms$getExtra().getStack(i).copy());
        }
    }
}
