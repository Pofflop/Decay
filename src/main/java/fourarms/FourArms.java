package fourarms;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;

public class FourArms implements ModInitializer {
    /** {viewer, player they just started seeing}. Sent at the end of the tick, after the spawn packet. */
    private final List<ServerPlayerEntity[]> newViewers = new ArrayList<>();

    @Override
    public void onInitialize() {
        ServerPlayNetworking.registerGlobalReceiver(Net.HOLD, (server, player, handler, buf, sender) -> {
            int slot = buf.readByte();
            int action = buf.readByte();
            server.execute(() -> {
                if (slot < 0 || slot > 1 || action < 0 || action >= ArmConfig.Action.values().length) return;
                if (!player.isAlive() || player.isSpectator()) return;
                HandState.of(player).actions.set(player, slot, ArmConfig.Action.values()[action]);
            });
        });

        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayerEntity) {
                newViewers.add(new ServerPlayerEntity[] {viewer, (ServerPlayerEntity) entity});
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                HandState.of(player).actions.tick(player);
            }
            for (ServerPlayerEntity[] pair : newViewers) {
                HandState.of(pair[1]).actions.sendState(pair[0], pair[1]);
            }
            newViewers.clear();
        });
    }
}
