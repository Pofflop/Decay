package fourarms;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/** Per player entity. The server uses {@link #actions}, the client uses the rest. */
public class HandState {
    /** Set while vanilla code is being run "as" one of the lower hands. */
    public HandSwap swap;

    /** What the lower hands are doing on the server. */
    public final HandActions actions = new HandActions();

    /** What the lower hands look like on the client. */
    public final Visual[] visuals = {new Visual(), new Visual()};

    public static class Visual {
        public int swingStart = -1000;
        public int miningUntil = -1000;
        public boolean using;
        public int useStart;
        public ItemStack useStack = ItemStack.EMPTY;
        public int cooldownStart = -1000;
        public float cooldownTicks;
    }

    public static HandState of(PlayerEntity player) {
        return ((ExtraHands) player).fourarms$getState();
    }

    public static ItemStack stack(PlayerEntity player, int slot) {
        return ((ExtraHands) player).fourarms$getExtra().getStack(slot);
    }
}
