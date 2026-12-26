package fourarms;

import net.minecraft.inventory.SimpleInventory;

public interface ExtraHands {
    /** Slot 0 = lower left, slot 1 = lower right. */
    SimpleInventory fourarms$getExtra();

    /** Everything else the lower hands need to remember about this player. */
    HandState fourarms$getState();
}
