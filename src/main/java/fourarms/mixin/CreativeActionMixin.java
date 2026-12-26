package fourarms.mixin;

import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class CreativeActionMixin {
    /** Vanilla ignores creative edits above slot 45; the lower hands are 46 and 47. */
    @ModifyConstant(method = "onCreativeInventoryAction", constant = @Constant(intValue = 45))
    private int fourarms$allowExtraSlots(int last) {
        return 47;
    }
}
