package fourarms;

import net.minecraft.inventory.SimpleInventory;

public interface ExtraHands {
    /** Slot 0 = lower left, slot 1 = lower right. */
    SimpleInventory fourarms$getExtra();

    /** Puts the given extra slot's item in the offhand; -1 puts everything back. */
    void fourarms$setActive(int slot);
}
