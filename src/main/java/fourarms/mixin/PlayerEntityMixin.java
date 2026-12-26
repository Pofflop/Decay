package fourarms.mixin;

import fourarms.ExtraHands;
import fourarms.HandState;
import fourarms.HandSwap;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements ExtraHands {
    @Shadow @Final public PlayerInventory inventory;

    @Unique private SimpleInventory fourarms$extra;
    @Override
    public SimpleInventory fourarms$getExtra() {
        if (fourarms$extra == null) fourarms$extra = new SimpleInventory(2);
        return fourarms$extra;
    }

    @Unique private HandState fourarms$state;

    @Override
    public HandState fourarms$getState() {
        if (fourarms$state == null) fourarms$state = new HandState();
        return fourarms$state;
    }

    /** Shield damage goes to the lower shield when that's the one that blocked. */
    @Inject(method = "damageShield", at = @At("HEAD"), cancellable = true)
    private void fourarms$damageLowerShield(float amount, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        if (player.isUsingItem() && player.getActiveItem().getUseAction() == UseAction.BLOCK) return;
        int slot = fourarms$getState().actions.blockingSlot(player);
        if (slot < 0) return;
        ci.cancel();
        if (amount < 3) return;
        ItemStack shield = fourarms$getExtra().getStack(slot);
        shield.damage(1 + MathHelper.floor(amount), player, p ->
                p.world.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_SHIELD_BREAK,
                        SoundCategory.PLAYERS, 0.8F, 1F));
    }

    /** Arrows (or rockets) held in another hand count as ammunition, as they would in an off hand. */
    @Inject(method = "getArrowType", at = @At("RETURN"), cancellable = true)
    private void fourarms$lowerAmmo(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        if (!(weapon.getItem() instanceof RangedWeaponItem)) return;
        PlayerEntity self = (PlayerEntity) (Object) this;
        Predicate<ItemStack> held = ((RangedWeaponItem) weapon.getItem()).getHeldProjectiles();
        // Creative mode invents an arrow when there are none; a real one still wins over that.
        if (!RangedWeaponItem.getHeldProjectile(self, held).isEmpty()) return;
        HandSwap swap = fourarms$getState().swap;
        if (swap != null && held.test(swap.upperStack())) {
            cir.setReturnValue(swap.upperStack());
            return;
        }
        for (int slot = 0; slot < 2; slot++) {
            ItemStack stack = fourarms$getExtra().getStack(slot);
            if (held.test(stack)) {
                cir.setReturnValue(stack);
                return;
            }
        }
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
        // Killed in the middle of a lower hand's action (thorns): put the hands back first,
        // or the item would be dropped twice.
        if (fourarms$getState().swap != null) fourarms$getState().swap.end();
        if (self.world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) return;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = fourarms$getExtra().removeStack(i);
            if (!stack.isEmpty() && !EnchantmentHelper.hasVanishingCurse(stack)) {
                self.dropItem(stack, true, false);
            }
        }
    }
}
