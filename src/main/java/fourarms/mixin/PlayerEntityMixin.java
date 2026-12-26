package fourarms.mixin;

import fourarms.ExtraHands;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements ExtraHands {
    @Shadow @Final public PlayerInventory inventory;

    @Unique private SimpleInventory fourarms$extra;
    @Override
    public SimpleInventory fourarms$getExtra() {
        if (fourarms$extra == null) fourarms$extra = new SimpleInventory(2);
        return fourarms$extra;
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void fourarms$save(NbtCompound tag, CallbackInfo ci) {
        for (int i = 0; i < 2; i++) {
            tag.put("FourArms" + i, fourarms$getExtra().getStack(i).writeNbt(new NbtCompound()));
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void fourarms$load(NbtCompound tag, CallbackInfo ci) {
        for (int i = 0; i < 2; i++) {
            fourarms$getExtra().setStack(i, ItemStack.fromNbt(tag.getCompound("FourArms" + i)));
        }
    }

    @Inject(method = "dropInventory", at = @At("HEAD"))
    private void fourarms$drop(CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self.world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) return;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = fourarms$getExtra().removeStack(i);
            if (!stack.isEmpty() && !EnchantmentHelper.hasVanishingCurse(stack)) {
                self.dropItem(stack, true, false);
            }
        }
    }
}
