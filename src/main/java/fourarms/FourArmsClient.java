package fourarms;

import fourarms.mixin.KeyBindingAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import org.lwjgl.glfw.GLFW;

public class FourArmsClient implements ClientModInitializer {
    private int active = -1;
    private boolean releasing;
    private KeyBinding driven;

    @Override
    public void onInitializeClient() {
        ArmConfig config = new ArmConfig();
        KeyBinding left = key("lower_left", GLFW.GLFW_KEY_G);
        KeyBinding right = key("lower_right", GLFW.GLFW_KEY_H);

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                if (driven != null) driven.setPressed(false);
                active = -1;
                releasing = false;
                return;
            }
            if (active == -1) {
                if (client.currentScreen != null || client.player.isSpectator()) return;
                int slot = left.isPressed() ? 0 : right.isPressed() ? 1 : -1;
                if (slot == -1) return;
                ArmConfig.Action action = config.get(slot, client.options.keySneak.isPressed());
                if (action == ArmConfig.Action.NONE) return;
                active = slot;
                driven = action == ArmConfig.Action.ATTACK ? client.options.keyAttack : client.options.keyUse;
                hold(client, active);
                driven.setPressed(true);
                KeyBindingAccessor accessor = (KeyBindingAccessor) driven;
                accessor.fourarms$setTimesPressed(accessor.fourarms$getTimesPressed() + 1);
            } else if (releasing) {
                // One tick after letting go, so bows fire before the item moves back.
                hold(client, -1);
                active = -1;
                releasing = false;
            } else if (client.currentScreen != null || !(active == 0 ? left : right).isPressed()) {
                driven.setPressed(false);
                releasing = true;
            } else {
                driven.setPressed(true);
            }
        });
    }

    private static void hold(MinecraftClient client, int slot) {
        ((ExtraHands) client.player).fourarms$setActive(slot);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(slot);
        ClientPlayNetworking.send(FourArms.HOLD, buf);
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fourarms." + name, InputUtil.Type.KEYSYM, code, "category.fourarms"));
    }
}
