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
    @Unique private int fourarms$active = -1;

    @Override
    public SimpleInventory fourarms$getExtra() {
        if (fourarms$extra == null) fourarms$extra = new SimpleInventory(2);
        return fourarms$extra;
    }

    @Override
    public void fourarms$setActive(int slot) {
        if (slot == fourarms$active) return;
        if (fourarms$active != -1) fourarms$swap(fourarms$active);
        fourarms$active = slot;
        if (slot != -1) fourarms$swap(slot);
    }

    @Unique
    private void fourarms$swap(int slot) {
        ItemStack offhand = inventory.offHand.get(0);
        inventory.offHand.set(0, fourarms$getExtra().getStack(slot));
        fourarms$getExtra().setStack(slot, offhand);
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void fourarms$save(NbtCompound tag, CallbackInfo ci) {
        for (int i = 0; i < 2; i++) {
            tag.put("FourArms" + i, fourarms$getExtra().getStack(i).writeNbt(new NbtCompound()));
        }
        tag.putInt("FourArmsActive", fourarms$active + 1);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void fourarms$load(NbtCompound tag, CallbackInfo ci) {
        for (int i = 0; i < 2; i++) {
            fourarms$getExtra().setStack(i, ItemStack.fromNbt(tag.getCompound("FourArms" + i)));
        }
        // If the game saved while a key was held, put the items back.
        fourarms$active = tag.getInt("FourArmsActive") - 1;
        fourarms$setActive(-1);
    }

    @Inject(method = "dropInventory", at = @At("HEAD"))
    private void fourarms$drop(CallbackInfo ci) {
        fourarms$setActive(-1);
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
