package fourarms;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.function.Consumer;

public final class Net {
    /** Client to server: a lower hand key went down or up. */
    public static final Identifier HOLD = new Identifier("fourarms", "hold");
    /** Server to client: a lower hand swung. */
    public static final Identifier SWING = new Identifier("fourarms", "swing");
    /** Server to client: what a player's lower hands hold and whether they're using it. */
    public static final Identifier STATE = new Identifier("fourarms", "state");
    /** Server to owner: a lower hand's attack is recharging. */
    public static final Identifier COOLDOWN = new Identifier("fourarms", "cooldown");

    /** Sends to the player and everyone who can see them. */
    public static void toViewers(ServerPlayerEntity player, Identifier id, Consumer<PacketByteBuf> write) {
        send(player, id, write);
        for (ServerPlayerEntity other : PlayerLookup.tracking(player)) {
            if (other != player) send(other, id, write);
        }
    }

    public static void send(ServerPlayerEntity to, Identifier id, Consumer<PacketByteBuf> write) {
        PacketByteBuf buf = PacketByteBufs.create();
        write.accept(buf);
        ServerPlayNetworking.send(to, id, buf);
    }
}
