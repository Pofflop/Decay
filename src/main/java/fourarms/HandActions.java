package fourarms;

import fourarms.mixin.CooldownAccessor;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Optional;
import java.util.function.Supplier;

/** Server side: what each lower hand is doing. One instance per player. */
public class HandActions {
    private final Arm[] arms = {new Arm(0), new Arm(1)};

    public void set(ServerPlayerEntity player, int slot, ArmConfig.Action action) {
        arms[slot].set(player, action);
    }

    public void tick(ServerPlayerEntity player) {
        for (Arm arm : arms) arm.tick(player);
    }

    private static class Arm {
        private final int slot;
        private ArmConfig.Action action = ArmConfig.Action.NONE;
        private long lastSwing = -1000;
        private int delay;
        private BlockPos mining;
        private float progress;
        private ItemStack using;
        private int useLeft;

        Arm(int slot) {
            this.slot = slot;
        }

        void set(ServerPlayerEntity player, ArmConfig.Action next) {
            stop(player);
            action = next;
            delay = 0;
            if (next == ArmConfig.Action.ATTACK) press(player);
        }

        private void stop(ServerPlayerEntity player) {
            if (using != null && using == stack(player)) {
                holding(player, () -> {
                    using.onStoppedUsing(player.world, player, useLeft);
                    return null;
                });
            }
            using = null;
            cracks(player, -1);
            mining = null;
        }

        void tick(ServerPlayerEntity player) {
            if (!player.isAlive() || player.isSpectator()) {
                action = ArmConfig.Action.NONE;
                using = null;
            }
            if (delay > 0) delay--;
            if (action == ArmConfig.Action.ATTACK) {
                mine(player);
            } else if (action == ArmConfig.Action.USE) {
                if (using != null) keepUsing(player);
                else if (delay == 0) use(player);
            }
        }

        /** A single click: hit whatever is in front. */
        private void press(ServerPlayerEntity player) {
            Entity target = target(player);
            if (target != null) {
                holding(player, () -> {
                    CooldownAccessor cooldown = (CooldownAccessor) player;
                    int upper = cooldown.fourarms$getCooldown();
                    cooldown.fourarms$setCooldown((int) Math.min(1000, player.world.getTime() - lastSwing));
                    // Without this, a second weapon hitting right after the first does nothing.
                    target.timeUntilRegen = 0;
                    player.attack(target);
                    target.timeUntilRegen = 0;
                    cooldown.fourarms$setCooldown(upper);
                    return null;
                });
                lastSwing = player.world.getTime();
            } else {
                BlockHitResult hit = block(player);
                if (hit.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = hit.getBlockPos();
                    player.world.getBlockState(pos).onBlockBreakStart(player.world, pos, player);
                } else {
                    lastSwing = player.world.getTime();
                }
            }
            swing(player);
        }

        private void mine(ServerPlayerEntity player) {
            ServerWorld world = player.getServerWorld();
            BlockHitResult hit = block(player);
            BlockPos pos = hit.getBlockPos();
            if (hit.getType() != HitResult.Type.BLOCK || target(player) != null
                    || !world.canPlayerModifyAt(player, pos)) {
                cracks(player, -1);
                mining = null;
                return;
            }
            if (!pos.equals(mining)) {
                cracks(player, -1);
                mining = pos;
                progress = 0;
            }
            if (delay > 0) return;
            BlockState state = world.getBlockState(pos);
            if (player.age % 5 == 0) swing(player);
            holding(player, () -> {
                progress += state.calcBlockBreakingDelta(player, world, pos);
                if (player.isCreative() || progress >= 1) {
                    if (player.interactionManager.tryBreakBlock(pos)) {
                        // Vanilla leaves the break sound to the breaker's own client.
                        player.networkHandler.sendPacket(new WorldEventS2CPacket(2001, pos, Block.getRawIdFromState(state), false));
                    }
                    cracks(player, -1);
                    mining = null;
                    delay = 5;
                } else {
                    cracks(player, (int) (progress * 10));
                }
                return null;
            });
        }

        private void cracks(ServerPlayerEntity player, int stage) {
            if (mining != null) {
                // A made-up id, so the crack overlay doesn't clash with the upper hand's.
                player.getServerWorld().setBlockBreakingInfo(-1 - player.getEntityId() * 2 - slot, mining, stage);
            }
        }

        private void use(ServerPlayerEntity player) {
            delay = 4;
            Entity target = target(player);
            BlockHitResult hit = block(player);
            holding(player, () -> {
                if (target != null && player.interact(target, Hand.MAIN_HAND).isAccepted()) {
                    swing(player);
                    return null;
                }
                ItemStack stack = player.getMainHandStack();
                if (target == null && hit.getType() == HitResult.Type.BLOCK) {
                    ActionResult result = player.interactionManager.interactBlock(player, player.world, stack, Hand.MAIN_HAND, hit);
                    if (result.isAccepted()) {
                        swing(player);
                        return null;
                    }
                }
                if (stack.isEmpty() || player.getItemCooldownManager().isCoolingDown(stack.getItem())) return null;
                boolean upperBusy = player.isUsingItem();
                TypedActionResult<ItemStack> result = stack.use(player.world, player, Hand.MAIN_HAND);
                player.inventory.main.set(player.inventory.selectedSlot, result.getValue());
                if (!upperBusy && player.isUsingItem()) player.clearActiveItem();
                if (result.getResult().isAccepted()) {
                    swing(player);
                    if (result.getValue().getMaxUseTime() > 0) {
                        using = result.getValue();
                        useLeft = using.getMaxUseTime();
                    }
                }
                return null;
            });
        }

        /** Eating, drinking, drawing a bow and so on. */
        private void keepUsing(ServerPlayerEntity player) {
            if (using != stack(player)) {
                using = null;
                return;
            }
            holding(player, () -> {
                using.usageTick(player.world, player, useLeft);
                UseAction kind = using.getUseAction();
                if (useLeft % 4 == 0 && (kind == UseAction.EAT || kind == UseAction.DRINK)) {
                    player.world.playSound(null, player.getX(), player.getY(), player.getZ(),
                            kind == UseAction.EAT ? using.getEatSound() : using.getDrinkSound(),
                            SoundCategory.PLAYERS, 0.8F, 1F);
                    swing(player);
                }
                if (--useLeft <= 0) {
                    ItemStack result = using.finishUsing(player.world, player);
                    player.inventory.main.set(player.inventory.selectedSlot, result);
                    using = null;
                    delay = 4;
                }
                return null;
            });
        }

        private ItemStack stack(ServerPlayerEntity player) {
            return ((ExtraHands) player).fourarms$getExtra().getStack(slot);
        }

        /**
         * Runs vanilla code as if this hand's item were the main hand. Everything is put back before
         * this returns, so nothing moves on screen and the hotbar is never changed.
         */
        private void holding(ServerPlayerEntity player, Supplier<Void> action) {
            int selected = player.inventory.selectedSlot;
            ItemStack upper = player.inventory.main.get(selected);
            ItemStack mine = stack(player);
            player.inventory.main.set(selected, mine);
            player.getAttributes().removeModifiers(upper.getAttributeModifiers(EquipmentSlot.MAINHAND));
            player.getAttributes().addTemporaryModifiers(mine.getAttributeModifiers(EquipmentSlot.MAINHAND));
            try {
                action.get();
            } finally {
                ItemStack after = player.inventory.main.get(selected);
                player.getAttributes().removeModifiers(mine.getAttributeModifiers(EquipmentSlot.MAINHAND));
                player.getAttributes().addTemporaryModifiers(upper.getAttributeModifiers(EquipmentSlot.MAINHAND));
                player.inventory.main.set(selected, upper);
                ((ExtraHands) player).fourarms$getExtra().setStack(slot, after);
            }
        }

        private void swing(ServerPlayerEntity player) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeInt(player.getEntityId());
            buf.writeByte(slot);
            ServerPlayNetworking.send(player, FourArms.SWING, buf);
            for (ServerPlayerEntity other : PlayerLookup.tracking(player)) {
                if (other != player) {
                    PacketByteBuf copy = PacketByteBufs.create();
                    copy.writeInt(player.getEntityId());
                    copy.writeByte(slot);
                    ServerPlayNetworking.send(other, FourArms.SWING, copy);
                }
            }
        }

        private static BlockHitResult block(ServerPlayerEntity player) {
            Vec3d from = player.getCameraPosVec(1);
            Vec3d to = from.add(player.getRotationVec(1).multiply(player.isCreative() ? 5 : 4.5));
            return player.world.raycast(new RaycastContext(from, to,
                    RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
        }

        /** The closest entity in reach, unless a block is in the way. */
        private static Entity target(ServerPlayerEntity player) {
            Vec3d from = player.getCameraPosVec(1);
            Vec3d to = from.add(player.getRotationVec(1).multiply(player.isCreative() ? 5 : 3));
            BlockHitResult wall = block(player);
            double best = from.squaredDistanceTo(to);
            if (wall.getType() == HitResult.Type.BLOCK) best = Math.min(best, from.squaredDistanceTo(wall.getPos()));
            Entity found = null;
            for (Entity entity : player.world.getOtherEntities(player, player.getBoundingBox().expand(7),
                    e -> !e.isSpectator() && e.collides() && !(e instanceof ItemEntity) && !(e instanceof ExperienceOrbEntity))) {
                Optional<Vec3d> point = entity.getBoundingBox().expand(entity.getTargetingMargin()).raycast(from, to);
                if (point.isPresent() && from.squaredDistanceTo(point.get()) < best) {
                    best = from.squaredDistanceTo(point.get());
                    found = entity;
                }
            }
            return found;
        }
    }
}
