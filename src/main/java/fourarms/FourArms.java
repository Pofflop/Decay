package fourarms;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;

public class FourArms implements ModInitializer {
    public static final Identifier HOLD = new Identifier("fourarms", "hold");

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(HOLD, (server, player, handler, buf, sender) -> {
            int slot = buf.readByte();
            server.execute(() -> {
                if (slot >= -1 && slot <= 1 && player.isAlive() && !player.isSpectator()) {
                    ((ExtraHands) player).fourarms$setActive(slot);
                }
            });
        });
    }
}
