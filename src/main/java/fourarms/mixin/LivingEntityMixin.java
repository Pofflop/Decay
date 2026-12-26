package fourarms.mixin;

import fourarms.HandState;
import fourarms.HandSwap;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "isUsingItem", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapUsing(CallbackInfoReturnable<Boolean> cir) {
        HandSwap swap = fourarms$swap();
        if (swap != null) cir.setReturnValue(swap.using != null);
    }

    @Inject(method = "getActiveHand", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapHand(CallbackInfoReturnable<Hand> cir) {
        if (fourarms$swap() != null) cir.setReturnValue(Hand.MAIN_HAND);
    }

    @Inject(method = "setCurrentHand", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapStart(Hand hand, CallbackInfo ci) {
        HandSwap swap = fourarms$swap();
        if (swap == null) return;
        swap.startUsing(((LivingEntity) (Object) this).getStackInHand(hand));
        ci.cancel();
    }

    @Inject(method = "clearActiveItem", at = @At("HEAD"), cancellable = true)
    private void fourarms$swapStop(CallbackInfo ci) {
        HandSwap swap = fourarms$swap();
        if (swap == null) return;
        swap.stopUsing();
        ci.cancel();
    }

    /** A shield raised in a lower hand blocks too. */
    @Inject(method = "isBlocking", at = @At("RETURN"), cancellable = true)
    private void fourarms$lowerShield(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !((Object) this instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        if (HandState.of(player).actions.blockingSlot(player) >= 0) cir.setReturnValue(true);
    }

    @Inject(method = "isHolding(Lnet/minecraft/item/Item;)Z", at = @At("RETURN"), cancellable = true)
    private void fourarms$lowerHolding(Item item, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !((Object) this instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) (Object) this;
        for (int slot = 0; slot < 2; slot++) {
            ItemStack stack = HandState.stack(player, slot);
            if (!stack.isEmpty() && stack.getItem() == item) cir.setReturnValue(true);
        }
    }

    /** A totem in a lower hand saves you, after the upper hands have had their turn. */
    @Inject(method = "tryUseTotem", at = @At("RETURN"), cancellable = true)
    private void fourarms$lowerTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || source.isOutOfWorld() || !((Object) this instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        for (int slot = 0; slot < 2; slot++) {
            ItemStack stack = HandState.stack(player, slot);
            if (stack.getItem() != Items.TOTEM_OF_UNDYING) continue;
            ItemStack used = stack.copy();
            stack.decrement(1);
            player.incrementStat(Stats.USED.getOrCreateStat(Items.TOTEM_OF_UNDYING));
            Criteria.USED_TOTEM.trigger(player, used);
            player.setHealth(1);
            player.clearStatusEffects();
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0));
            player.world.sendEntityStatus(player, (byte) 35);
            cir.setReturnValue(true);
            return;
        }
    }

    @Unique
    private HandSwap fourarms$swap() {
        return (Object) this instanceof PlayerEntity ? HandState.of((PlayerEntity) (Object) this).swap : null;
    }
}
