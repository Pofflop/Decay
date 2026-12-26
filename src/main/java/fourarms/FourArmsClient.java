package fourarms;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import org.lwjgl.glfw.GLFW;

public class FourArmsClient implements ClientModInitializer {
    private int sent = -1;

    @Override
    public void onInitializeClient() {
        KeyBinding left = key("lower_left", GLFW.GLFW_KEY_G);
        KeyBinding right = key("lower_right", GLFW.GLFW_KEY_H);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                sent = -1;
                return;
            }
            int wanted = -1;
            if (client.currentScreen == null) {
                if (left.isPressed()) wanted = 0;
                else if (right.isPressed()) wanted = 1;
            }
            if (wanted != sent) {
                sent = wanted;
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeByte(wanted);
                ClientPlayNetworking.send(FourArms.HOLD, buf);
            }
        });
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fourarms." + name, InputUtil.Type.KEYSYM, code, "category.fourarms"));
    }
}
