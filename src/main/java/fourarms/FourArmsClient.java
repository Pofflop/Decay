package fourarms;

import fourarms.client.ArmHud;
import fourarms.client.ClientArms;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.UseAction;
import org.lwjgl.glfw.GLFW;

public class FourArmsClient implements ClientModInitializer {
    private final boolean[] down = new boolean[2];

    @Override
    public void onInitializeClient() {
        ArmConfig config = new ArmConfig();
        KeyBinding[] keys = {key("lower_left", GLFW.GLFW_KEY_G), key("lower_right", GLFW.GLFW_KEY_H)};
        for (KeyBinding key : keys) ArmHud.KEY_NAMES.add(() -> key.getBoundKeyLocalizedText().getString());

        ClientArms.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientArms.tick(client);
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
                if (action == ArmConfig.Action.ATTACK && config.smart()
                        && isForUsing(HandState.stack(client.player, slot).getUseAction())) {
                    action = ArmConfig.Action.USE;
                }
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeByte(slot);
                buf.writeByte(action.ordinal());
                ClientPlayNetworking.send(Net.HOLD, buf);
            }
        });
    }

    /** Things nobody means to hit with. Tridents are left out: they're weapons. */
    private static boolean isForUsing(UseAction action) {
        return action == UseAction.BLOCK || action == UseAction.EAT || action == UseAction.DRINK
                || action == UseAction.BOW || action == UseAction.CROSSBOW;
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fourarms." + name, InputUtil.Type.KEYSYM, code, "category.fourarms"));
    }
}
