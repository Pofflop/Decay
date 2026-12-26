package fourarms;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.WeakHashMap;

public class FourArms implements ModInitializer {
    public static final Identifier HOLD = new Identifier("fourarms", "hold");
    public static final Identifier SWING = new Identifier("fourarms", "swing");

    private static final Map<ServerPlayerEntity, HandActions> HANDS = new WeakHashMap<>();

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(HOLD, (server, player, handler, buf, sender) -> {
            int slot = buf.readByte();
            int action = buf.readByte();
            server.execute(() -> {
                if (slot < 0 || slot > 1 || action < 0 || action >= ArmConfig.Action.values().length) return;
                if (!player.isAlive() || player.isSpectator()) return;
                HANDS.computeIfAbsent(player, p -> new HandActions()).set(player, slot, ArmConfig.Action.values()[action]);
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                HandActions hands = HANDS.get(player);
                if (hands != null) hands.tick(player);
            }
        });
    }
}
