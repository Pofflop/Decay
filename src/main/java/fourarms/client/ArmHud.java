package fourarms.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fourarms.HandState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The two side slots next to the hotbar, with their recharge and use bars. */
public final class ArmHud {
    /** Short names of the two keys, shown in empty slots. Set by the client entry point. */
    public static final List<Supplier<String>> KEY_NAMES = new ArrayList<>();

    public static void slots(float tickDelta, MatrixStack matrices) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(client.getCameraEntity() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) client.getCameraEntity();
        int middle = client.getWindow().getScaledWidth() / 2;
        int top = client.getWindow().getScaledHeight() - 24;
        // Hotbar is 91 each side of the middle; leave two 20 pixel slots of space.
        int[] lefts = {middle - 91 - 40 - 24, middle + 91 + 40};
        for (int i = 0; i < 2; i++) {
            int x = lefts[i];
            // Black outline with cut corners.
            DrawableHelper.fill(matrices, x + 1, top, x + 23, top + 1, 0xFF000000);
            DrawableHelper.fill(matrices, x + 1, top + 23, x + 23, top + 24, 0xFF000000);
            DrawableHelper.fill(matrices, x, top + 1, x + 1, top + 23, 0xFF000000);
            DrawableHelper.fill(matrices, x + 23, top + 1, x + 24, top + 23, 0xFF000000);
            // Dark frame, drawn as rings so nothing solid sits behind the slot.
            ring(matrices, x + 1, top + 1, 22, 0xFF7A7A7A, 0xFF262626);
            ring(matrices, x + 2, top + 2, 20, 0xFF4A4A4A, 0xFF4A4A4A);
            // Vanilla slot shading with a see-through middle.
            ring(matrices, x + 3, top + 3, 18, 0xC0373737, 0xC0FFFFFF);
            DrawableHelper.fill(matrices, x + 4, top + 4, x + 20, top + 20, 0x508B8B8B);
        }
        RenderSystem.enableRescaleNormal();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int i = 0; i < 2; i++) {
            ItemStack stack = HandState.stack(player, i);
            if (stack.isEmpty()) continue;
            client.getItemRenderer().renderInGuiWithOverrides(stack, lefts[i] + 4, top + 4);
            client.getItemRenderer().renderGuiItemOverlay(client.textRenderer, stack, lefts[i] + 4, top + 4);
        }
        RenderSystem.disableRescaleNormal();

        // Drawn over the items.
        RenderSystem.disableDepthTest();
        for (int i = 0; i < 2; i++) {
            int x = lefts[i] + 4;
            int y = top + 4;
            ItemStack stack = HandState.stack(player, i);
            HandState.Visual visual = HandState.of(player).visuals[i];

            float charge = charge(player, i, tickDelta);
            if (charge < 1) {
                int filled = (int) (16 * charge);
                DrawableHelper.fill(matrices, x, y, x + 16, y + 16 - filled, 0x80000000);
                DrawableHelper.fill(matrices, x, y + 16 - filled - 1, x + 16, y + 16 - filled, 0xFFFFFFFF);
            }
            if (visual.using) {
                float used = player.age - visual.useStart + tickDelta;
                UseAction action = stack.getUseAction();
                // How long until the use is "done": eaten, fully drawn, or raised.
                float full = action == UseAction.BOW ? 20
                        : action == UseAction.BLOCK ? 5
                        : action == UseAction.SPEAR ? 10
                        : action == UseAction.CROSSBOW ? stack.getMaxUseTime() - 3
                        : stack.getMaxUseTime();
                float done = MathHelper.clamp(used / Math.max(1, full), 0, 1);
                DrawableHelper.fill(matrices, x, y + 14, x + 16, y + 16, 0xFF000000);
                DrawableHelper.fill(matrices, x, y + 14, x + (int) (16 * done), y + 15,
                        done < 1 ? 0xFFE8C840 : 0xFF50E050);
            }
            if (stack.isEmpty() && i < KEY_NAMES.size()) {
                String name = KEY_NAMES.get(i).get();
                if (name.length() <= 3) {
                    client.textRenderer.drawWithShadow(matrices, name,
                            x + 8 - client.textRenderer.getWidth(name) / 2F, y + 4, 0x80FFFFFF);
                }
            }
        }
        RenderSystem.enableDepthTest();
    }

    /** Short bars either side of the crosshair while a lower hand recharges. */
    public static void crosshair(MatrixStack matrices) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.attackIndicator == AttackIndicator.OFF
                || !client.options.getPerspective().isFirstPerson()) return;
        int middle = client.getWindow().getScaledWidth() / 2;
        int y = client.getWindow().getScaledHeight() / 2 + 6;
        for (int i = 0; i < 2; i++) {
            float charge = charge(client.player, i, client.getTickDelta());
            if (charge >= 1) continue;
            int x = i == 0 ? middle - 15 : middle + 5;
            DrawableHelper.fill(matrices, x, y, x + 10, y + 3, 0xA0000000);
            DrawableHelper.fill(matrices, x + 1, y + 1, x + 1 + (int) (8 * charge), y + 2, 0xFFFFFFFF);
        }
    }

    private static float charge(PlayerEntity player, int slot, float tickDelta) {
        HandState.Visual visual = HandState.of(player).visuals[slot];
        if (visual.cooldownTicks <= 0) return 1;
        return MathHelper.clamp((player.age - visual.cooldownStart + tickDelta) / visual.cooldownTicks, 0, 1);
    }

    private static void ring(MatrixStack matrices, int x, int y, int size, int topLeft, int bottomRight) {
        DrawableHelper.fill(matrices, x, y, x + size - 1, y + 1, topLeft);
        DrawableHelper.fill(matrices, x, y + 1, x + 1, y + size - 1, topLeft);
        DrawableHelper.fill(matrices, x + 1, y + size - 1, x + size, y + size, bottomRight);
        DrawableHelper.fill(matrices, x + size - 1, y + 1, x + size, y + size - 1, bottomRight);
    }
}
