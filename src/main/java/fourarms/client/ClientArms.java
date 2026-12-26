package fourarms.client;

import fourarms.HandActions;
import fourarms.HandState;
import fourarms.HandSwap;
import fourarms.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

/** Keeps the client's copy of everyone's lower hands, and makes their particles. */
public final class ClientArms {
    private static final Random RANDOM = new Random();

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(Net.STATE, (client, handler, buf, sender) -> {
            int id = buf.readInt();
            ItemStack[] stacks = new ItemStack[2];
            boolean[] using = new boolean[2];
            int[] used = new int[2];
            for (int i = 0; i < 2; i++) {
                stacks[i] = buf.readItemStack();
                using[i] = buf.readBoolean();
                used[i] = buf.readInt();
            }
            client.execute(() -> {
                PlayerEntity player = player(client, id);
                if (player == null) return;
                for (int i = 0; i < 2; i++) state(client, player, i, stacks[i], using[i], used[i]);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.SWING, (client, handler, buf, sender) -> {
            int id = buf.readInt();
            int slot = buf.readByte();
            int kind = buf.readByte();
            client.execute(() -> {
                PlayerEntity player = player(client, id);
                if (player == null) return;
                HandState.Visual visual = HandState.of(player).visuals[slot];
                // Like vanilla, a swing only restarts once it's half done, so mining doesn't stutter.
                int since = player.age - visual.swingStart;
                if (since < 0 || since >= ArmAngles.SWING_TICKS / 2) visual.swingStart = player.age;
                if (kind == HandActions.MINING) visual.miningUntil = player.age + 4;
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.COOLDOWN, (client, handler, buf, sender) -> {
            int slot = buf.readByte();
            float ticks = buf.readFloat();
            client.execute(() -> {
                if (client.player == null) return;
                HandState.Visual visual = HandState.of(client.player).visuals[slot];
                visual.cooldownStart = client.player.age;
                visual.cooldownTicks = ticks;
            });
        });
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.isPaused()) return;
        for (PlayerEntity player : client.world.getPlayers()) {
            for (int slot = 0; slot < 2; slot++) {
                HandState.Visual visual = HandState.of(player).visuals[slot];
                ItemStack stack = HandState.stack(player, slot);
                if (visual.using && stack.getUseAction() == UseAction.EAT) {
                    int left = stack.getMaxUseTime() - (player.age - visual.useStart);
                    if (left > 0 && HandActions.isConsumeTick(stack, left)) crumbs(client, player, stack, 5);
                }
                if (player.age < visual.miningUntil) chips(client, player);
                // Some items (and mods) do their visuals from the client's inventory tick.
                if (player == client.player && !stack.isEmpty()) {
                    HandSwap.run(player, slot, false, visual.using ? stack : null,
                            stack.getMaxUseTime() - (player.age - visual.useStart),
                            swap -> player.getMainHandStack()
                                    .inventoryTick(client.world, player, player.inventory.selectedSlot, true));
                }
            }
        }
    }

    private static void state(MinecraftClient client, PlayerEntity player, int slot,
                              ItemStack stack, boolean using, int used) {
        HandState.Visual visual = HandState.of(player).visuals[slot];
        // A meal that ran to the end gets the last burst of crumbs.
        if (visual.using && !using && visual.useStack.getUseAction() == UseAction.EAT
                && player.age - visual.useStart >= visual.useStack.getMaxUseTime() - 3) {
            crumbs(client, player, visual.useStack, 16);
        }
        ((fourarms.ExtraHands) player).fourarms$getExtra().setStack(slot, stack);
        if (using) {
            // Don't restart the animation on a refresh that only drifted by a tick or two.
            if (!visual.using || Math.abs(player.age - used - visual.useStart) > 4) visual.useStart = player.age - used;
            visual.useStack = stack.copy();
        }
        visual.using = using;
    }

    private static PlayerEntity player(MinecraftClient client, int id) {
        if (client.world == null) return null;
        Entity entity = client.world.getEntityById(id);
        return entity instanceof PlayerEntity ? (PlayerEntity) entity : null;
    }

    /** The crumbs vanilla spits out in front of the mouth. */
    private static void crumbs(MinecraftClient client, PlayerEntity player, ItemStack stack, int count) {
        float pitch = -player.pitch * 0.017453292F;
        float yaw = -player.yaw * 0.017453292F;
        for (int i = 0; i < count; i++) {
            Vec3d speed = new Vec3d((RANDOM.nextFloat() - 0.5) * 0.1, RANDOM.nextFloat() * 0.1 + 0.1, 0)
                    .rotateX(pitch).rotateY(yaw);
            Vec3d at = new Vec3d((RANDOM.nextFloat() - 0.5) * 0.3, -RANDOM.nextFloat() * 0.6 - 0.3, 0.6)
                    .rotateX(pitch).rotateY(yaw).add(player.getX(), player.getEyeY(), player.getZ());
            client.world.addParticle(new ItemStackParticleEffect(ParticleTypes.ITEM, stack.copy()),
                    at.x, at.y, at.z, speed.x, speed.y + 0.05, speed.z);
        }
    }

    /** The chips that fly off a block while it's being mined. */
    private static void chips(MinecraftClient client, PlayerEntity player) {
        HitResult hit = player.raycast(4.5, 1, false);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockHitResult block = (BlockHitResult) hit;
        BlockPos pos = block.getBlockPos();
        client.particleManager.addBlockBreakingParticles(pos, block.getSide());
        if (player.age % 4 == 0) {
            BlockSoundGroup sounds = client.world.getBlockState(pos).getSoundGroup();
            client.world.playSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sounds.getHitSound(),
                    SoundCategory.BLOCKS, (sounds.getVolume() + 1) / 8, sounds.getPitch() * 0.5F, false);
        }
    }
}
