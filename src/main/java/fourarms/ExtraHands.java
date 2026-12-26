package fourarms;

import net.minecraft.inventory.SimpleInventory;

public interface ExtraHands {
    /** Slot 0 = lower left, slot 1 = lower right. */
    SimpleInventory fourarms$getExtra();

    /** Swaps the given extra slot's item into the selected hotbar slot; -1 puts it back. */
    void fourarms$setActive(int slot);
}
