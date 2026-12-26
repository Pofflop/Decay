package fourarms;

import fourarms.mixin.UseStateAccessor;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.function.Consumer;

/**
 * Makes vanilla (and modded) code believe a lower hand is the main hand, for the length of one call.
 * Item use is faked the same way: while a swap is active, "is this player using an item" answers for the
 * lower hand, and starting or stopping a use only changes this object. The upper hands are not touched.
 */
public final class HandSwap {
    /** The item this hand is in the middle of using, or null. Callbacks may change it. */
    public ItemStack using;
    public int useLeft;

    private final PlayerEntity player;
    private final int slot;
    private final boolean moveItem;
    private final boolean attributes;
    private int selected;
    private ItemStack upper;
    private ItemStack mine;
    private ItemStack savedActive;
    private int savedLeft;
    private boolean ended;

    private HandSwap(PlayerEntity player, int slot, boolean moveItem, boolean attributes, ItemStack using, int useLeft) {
        this.player = player;
        this.slot = slot;
        this.moveItem = moveItem;
        this.attributes = attributes;
        this.using = using;
        this.useLeft = useLeft;
    }

    /** Runs the action with this hand's item in the main hand. attributes: also use its damage and speed. */
    public static HandSwap run(PlayerEntity player, int slot, boolean attributes,
                               ItemStack using, int useLeft, Consumer<HandSwap> action) {
        return new HandSwap(player, slot, true, attributes, using, useLeft).go(action);
    }

    /** Only fakes the item use, so a lower bow or shield can be drawn in its "in use" shape. */
    public static void pretendUsing(PlayerEntity player, int slot, ItemStack using, int useLeft, Runnable action) {
        new HandSwap(player, slot, false, false, using, useLeft).go(swap -> action.run());
    }

    private HandSwap go(Consumer<HandSwap> action) {
        HandState state = HandState.of(player);
        if (state.swap != null) return this; // never nest: the outer swap owns the main hand
        begin(state);
        try {
            action.accept(this);
        } finally {
            end();
        }
        return this;
    }

    private void begin(HandState state) {
        UseStateAccessor use = (UseStateAccessor) player;
        savedActive = use.fourarms$getActiveItem();
        savedLeft = use.fourarms$getUseLeft();
        use.fourarms$setActiveItem(using == null ? ItemStack.EMPTY : using);
        use.fourarms$setUseLeft(using == null ? 0 : useLeft);
        if (moveItem) {
            selected = player.inventory.selectedSlot;
            upper = player.inventory.main.get(selected);
            mine = HandState.stack(player, slot);
            player.inventory.main.set(selected, mine);
            if (attributes) {
                player.getAttributes().removeModifiers(upper.getAttributeModifiers(EquipmentSlot.MAINHAND));
                player.getAttributes().addTemporaryModifiers(mine.getAttributeModifiers(EquipmentSlot.MAINHAND));
            }
        }
        state.swap = this;
    }

    /** Safe to call twice. Dying in the middle of a swap calls this before the inventory drops. */
    public void end() {
        if (ended) return;
        ended = true;
        HandState.of(player).swap = null;
        UseStateAccessor use = (UseStateAccessor) player;
        use.fourarms$setActiveItem(savedActive);
        use.fourarms$setUseLeft(savedLeft);
        if (!moveItem) return;
        ItemStack after = player.inventory.main.get(selected);
        if (attributes) {
            player.getAttributes().removeModifiers(mine.getAttributeModifiers(EquipmentSlot.MAINHAND));
            player.getAttributes().addTemporaryModifiers(upper.getAttributeModifiers(EquipmentSlot.MAINHAND));
        }
        player.inventory.main.set(selected, upper);
        ((ExtraHands) player).fourarms$getExtra().setStack(slot, after);
    }

    /** The upper hand's item, which is out of the inventory while the swap lasts. */
    public ItemStack upperStack() {
        return moveItem ? upper : ItemStack.EMPTY;
    }

    /** Vanilla asked to start using the main hand item. */
    public void startUsing(ItemStack stack) {
        if (stack.isEmpty() || using != null) return;
        using = stack;
        useLeft = stack.getMaxUseTime();
        UseStateAccessor use = (UseStateAccessor) player;
        use.fourarms$setActiveItem(stack);
        use.fourarms$setUseLeft(useLeft);
    }

    public void stopUsing() {
        using = null;
        UseStateAccessor use = (UseStateAccessor) player;
        use.fourarms$setActiveItem(ItemStack.EMPTY);
        use.fourarms$setUseLeft(0);
    }
}
