package fourarms;

import fourarms.client.Swings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import org.lwjgl.glfw.GLFW;

public class FourArmsClient implements ClientModInitializer {
    private final boolean[] down = new boolean[2];

    @Override
    public void onInitializeClient() {
        ArmConfig config = new ArmConfig();
        KeyBinding[] keys = {key("lower_left", GLFW.GLFW_KEY_G), key("lower_right", GLFW.GLFW_KEY_H)};

        ClientPlayNetworking.registerGlobalReceiver(FourArms.SWING, (client, handler, buf, sender) -> {
            int entity = buf.readInt();
            int slot = buf.readByte();
            client.execute(() -> Swings.start(entity, slot));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            for (int slot = 0; slot < 2; slot++) {
                if (client.player == null) {
                    down[slot] = false;
                    continue;
                }
                boolean pressed = client.currentScreen == null && keys[slot].isPressed();
                if (pressed == down[slot]) continue;
                down[slot] = pressed;
                ArmConfig.Action action = pressed
                        ? config.get(slot, client.options.keySneak.isPressed()) : ArmConfig.Action.NONE;
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeByte(slot);
                buf.writeByte(action.ordinal());
                ClientPlayNetworking.send(FourArms.HOLD, buf);
            }
        });
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fourarms." + name, InputUtil.Type.KEYSYM, code, "category.fourarms"));
    }
}
