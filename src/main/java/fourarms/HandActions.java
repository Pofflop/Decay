package fourarms;

import fourarms.mixin.CooldownAccessor;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Optional;

/** Server side: what each lower hand is doing. One instance per player entity. */
public class HandActions {
    public static final int PUNCH = 0;
    public static final int MINING = 1;

    private final Arm[] arms = {new Arm(0), new Arm(1)};
    private final Passives passives = new Passives();
    private final ItemStack[] sentStacks = {null, null};
    private final boolean[] sentUsing = new boolean[2];

    public void set(ServerPlayerEntity player, int slot, ArmConfig.Action action) {
        arms[slot].set(player, action);
    }

    public void tick(ServerPlayerEntity player) {
        for (Arm arm : arms) arm.tick(player);
        passives.tick(player);
        sync(player);
    }

    /** Lets the item tick as if it were the selected one. */
    void inventoryTick(ServerPlayerEntity player, int slot) {
        HandSwap.run(player, slot, false, arms[slot].using, arms[slot].useLeft, swap -> player.getMainHandStack()
                .inventoryTick(player.world, player, player.inventory.selectedSlot, true));
    }

    /** The item a lower hand is using, or null. */
    public ItemStack using(int slot) {
        return arms[slot].using;
    }

    /** The lower hand with a raised shield, or -1. Like vanilla, it takes 5 ticks to come up. */
    public int blockingSlot(ServerPlayerEntity player) {
        for (Arm arm : arms) {
            if (arm.using != null && arm.using == HandState.stack(player, arm.slot)
                    && arm.using.getUseAction() == UseAction.BLOCK
                    && arm.using.getMaxUseTime() - arm.useLeft >= 5) {
                return arm.slot;
            }
        }
        return -1;
    }

    /** Tells the clients whenever a lower item or its in-use state changes. */
    private void sync(ServerPlayerEntity player) {
        boolean changed = player.age % 100 == 0;
        for (int i = 0; i < 2; i++) {
            ItemStack stack = HandState.stack(player, i);
            boolean using = arms[i].using != null;
            if (sentStacks[i] == null || !ItemStack.areEqual(sentStacks[i], stack) || sentUsing[i] != using) {
                changed = true;
                sentStacks[i] = stack.copy();
                sentUsing[i] = using;
            }
        }
        if (changed) Net.toViewers(player, Net.STATE, buf -> write(buf, player));
    }

    public void sendState(ServerPlayerEntity viewer, ServerPlayerEntity player) {
        Net.send(viewer, Net.STATE, buf -> write(buf, player));
    }

    private void write(PacketByteBuf buf, ServerPlayerEntity player) {
        buf.writeInt(player.getEntityId());
        for (int i = 0; i < 2; i++) {
            ItemStack using = arms[i].using;
            buf.writeItemStack(HandState.stack(player, i));
            buf.writeBoolean(using != null);
            buf.writeInt(using == null ? 0 : using.getMaxUseTime() - arms[i].useLeft);
        }
    }

    /** The same timing vanilla uses for eating sounds and crumbs. */
    public static boolean isConsumeTick(ItemStack stack, int useLeft) {
        int used = stack.getMaxUseTime() - useLeft;
        return used > (int) (stack.getMaxUseTime() * 0.21875F) && useLeft % 4 == 0;
    }

    private static class Arm {
        private final int slot;
        private ArmConfig.Action action = ArmConfig.Action.NONE;
        private long lastSwing = -1000;
        private int delay;
        private BlockPos mining;
        private ItemStack miningWith;
        private float progress;
        private int miningTicks;
        ItemStack using;
        int useLeft;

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
            if (using != null && using == HandState.stack(player, slot)) {
                HandSwap.run(player, slot, false, using, useLeft,
                        swap -> swap.using.onStoppedUsing(player.world, player, swap.useLeft));
            }
            using = null;
            stopMining(player);
        }

        void tick(ServerPlayerEntity player) {
            if (!player.isAlive() || player.isSpectator()) {
                action = ArmConfig.Action.NONE;
                using = null;
                stopMining(player);
                return;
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
            if (target == null) {
                BlockHitResult hit = block(player);
                if (hit.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = hit.getBlockPos();
                    player.world.getBlockState(pos).onBlockBreakStart(player.world, pos, player);
                    swing(player, MINING);
                    return;
                }
            }
            HandSwap.run(player, slot, true, null, 0, swap -> {
                CooldownAccessor cooldown = (CooldownAccessor) player;
                int upper = cooldown.fourarms$getCooldown();
                cooldown.fourarms$setCooldown((int) Math.min(1000, player.world.getTime() - lastSwing));
                if (target != null) {
                    // A charged hit ignores the target's hurt immunity, so arms can strike together.
                    // A spammed one doesn't, or mashing the key would beat every weapon.
                    boolean charged = player.getAttackCooldownProgress(0.5F) > 0.9F;
                    int immunity = target.timeUntilRegen;
                    if (charged) target.timeUntilRegen = 0;
                    player.attack(target);
                    if (charged) target.timeUntilRegen = immunity;
                }
                float ticks = player.getAttackCooldownProgressPerTick();
                Net.send(player, Net.COOLDOWN, buf -> {
                    buf.writeByte(slot);
                    buf.writeFloat(ticks);
                });
                cooldown.fourarms$setCooldown(upper);
            });
            lastSwing = player.world.getTime();
            swing(player, PUNCH);
        }

        private void mine(ServerPlayerEntity player) {
            ServerWorld world = player.getServerWorld();
            BlockHitResult hit = block(player);
            BlockPos pos = hit.getBlockPos();
            if (hit.getType() != HitResult.Type.BLOCK || target(player) != null
                    || !world.canPlayerModifyAt(player, pos)) {
                stopMining(player);
                return;
            }
            ItemStack tool = HandState.stack(player, slot);
            if (!pos.equals(mining) || tool != miningWith) {
                stopMining(player);
                mining = pos;
                miningWith = tool;
                progress = 0;
                miningTicks = 0;
            }
            if (delay > 0) return;
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) return;
            if (miningTicks % 3 == 0) swing(player, MINING);
            miningTicks++;
            HandSwap.run(player, slot, false, null, 0, swap -> {
                progress += state.calcBlockBreakingDelta(player, world, pos);
                if (player.isCreative() || progress >= 1) {
                    if (player.interactionManager.tryBreakBlock(pos)) {
                        // Vanilla leaves the break sound to the breaker's own client.
                        player.networkHandler.sendPacket(
                                new WorldEventS2CPacket(2001, pos, Block.getRawIdFromState(state), false));
                    }
                    stopMining(player);
                    delay = 5;
                } else {
                    cracks(player, (int) (progress * 10));
                }
            });
        }

        private void stopMining(ServerPlayerEntity player) {
            cracks(player, -1);
            mining = null;
            miningWith = null;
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
            boolean[] swung = new boolean[1];
            HandSwap done = HandSwap.run(player, slot, false, null, 0, swap -> {
                if (target != null && player.interact(target, Hand.MAIN_HAND).isAccepted()) {
                    swung[0] = true;
                    return;
                }
                ItemStack stack = player.getMainHandStack();
                if (target == null && hit.getType() == HitResult.Type.BLOCK
                        && player.world.canPlayerModifyAt(player, hit.getBlockPos())) {
                    ActionResult result = player.interactionManager
                            .interactBlock(player, player.world, stack, Hand.MAIN_HAND, hit);
                    if (result.isAccepted()) {
                        swung[0] = true;
                        return;
                    }
                }
                if (stack.isEmpty() || player.getItemCooldownManager().isCoolingDown(stack.getItem())) return;
                TypedActionResult<ItemStack> result = stack.use(player.world, player, Hand.MAIN_HAND);
                player.inventory.main.set(player.inventory.selectedSlot, result.getValue());
                if (swap.using != null) swap.using = player.getMainHandStack();
                // Instant items (pearls, snowballs) flick the arm. Raising a shield doesn't.
                else if (result.getResult().isAccepted()) swung[0] = true;
            });
            using = done.using;
            useLeft = done.useLeft;
            if (swung[0]) swing(player, PUNCH);
        }

        /** Eating, drinking, drawing a bow, blocking and so on. */
        private void keepUsing(ServerPlayerEntity player) {
            ItemStack stack = HandState.stack(player, slot);
            boolean disabled = stack.getUseAction() == UseAction.BLOCK
                    && player.getItemCooldownManager().isCoolingDown(stack.getItem());
            if (using != stack || stack.isEmpty() || disabled) {
                using = null;
                return;
            }
            HandSwap done = HandSwap.run(player, slot, false, using, useLeft, swap -> {
                ItemStack item = swap.using;
                item.usageTick(player.world, player, swap.useLeft);
                UseAction kind = item.getUseAction();
                if ((kind == UseAction.EAT || kind == UseAction.DRINK) && isConsumeTick(item, swap.useLeft)) {
                    player.world.playSound(null, player.getX(), player.getY(), player.getZ(),
                            kind == UseAction.EAT ? item.getEatSound() : item.getDrinkSound(),
                            SoundCategory.PLAYERS, 0.5F + 0.5F * player.getRandom().nextInt(2),
                            MathHelper.nextFloat(player.getRandom(), 0.8F, 1.2F));
                }
                if (swap.using != null && --swap.useLeft <= 0 && !item.isUsedOnRelease()) {
                    ItemStack result = item.finishUsing(player.world, player);
                    player.inventory.main.set(player.inventory.selectedSlot, result);
                    swap.stopUsing();
                    delay = 4;
                }
            });
            using = done.using;
            useLeft = done.useLeft;
        }

        private void swing(ServerPlayerEntity player, int kind) {
            Net.toViewers(player, Net.SWING, buf -> {
                buf.writeInt(player.getEntityId());
                buf.writeByte(slot);
                buf.writeByte(kind);
            });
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
                    e -> !e.isSpectator() && e.collides() && !(e instanceof ItemEntity)
                            && !(e instanceof ExperienceOrbEntity) && e.getRootVehicle() != player.getRootVehicle())) {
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
