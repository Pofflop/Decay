package fourarms;

import com.google.common.collect.Multimap;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.NetworkSyncedItem;
import net.minecraft.network.Packet;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What an item does just by being held: its inventory tick and its non-weapon attribute bonuses. */
class Passives {
    private static class Bonus {
        final EntityAttribute attribute;
        final UUID id;
        final double value;
        final EntityAttributeModifier.Operation operation;

        Bonus(EntityAttribute attribute, UUID id, double value, EntityAttributeModifier.Operation operation) {
            this.attribute = attribute;
            this.id = id;
            this.value = value;
            this.operation = operation;
        }

        boolean same(Bonus other) {
            return attribute == other.attribute && id.equals(other.id)
                    && value == other.value && operation == other.operation;
        }
    }

    private final List<List<Bonus>> applied = new ArrayList<>();

    Passives() {
        applied.add(new ArrayList<>());
        applied.add(new ArrayList<>());
    }

    void tick(ServerPlayerEntity player) {
        for (int slot = 0; slot < 2; slot++) {
            bonuses(player, slot);
            if (HandState.stack(player, slot).isEmpty()) continue;
            HandState.of(player).actions.inventoryTick(player, slot);
            ItemStack stack = HandState.stack(player, slot);
            if (stack.getItem() instanceof NetworkSyncedItem) {
                // Maps: vanilla only sends the picture for items in the normal inventory.
                Packet<?> packet = ((NetworkSyncedItem) stack.getItem()).createSyncPacket(stack, player.world, player);
                if (packet != null) player.networkHandler.sendPacket(packet);
            }
        }
    }

    /**
     * Attack damage and speed are left out: they belong to whichever hand is swinging.
     * Everything else stacks with the upper hands, under an id of its own per lower hand.
     */
    private void bonuses(ServerPlayerEntity player, int slot) {
        ItemStack stack = HandState.stack(player, slot);
        List<Bonus> wanted = new ArrayList<>();
        if (!stack.isEmpty()) {
            for (EquipmentSlot hand : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                Multimap<EntityAttribute, EntityAttributeModifier> modifiers = stack.getAttributeModifiers(hand);
                for (Map.Entry<EntityAttribute, EntityAttributeModifier> entry : modifiers.entries()) {
                    if (entry.getKey() == EntityAttributes.GENERIC_ATTACK_DAMAGE
                            || entry.getKey() == EntityAttributes.GENERIC_ATTACK_SPEED) continue;
                    EntityAttributeModifier modifier = entry.getValue();
                    UUID id = new UUID(modifier.getId().getMostSignificantBits() ^ 0x4A524D53L,
                            modifier.getId().getLeastSignificantBits() ^ (slot + 1));
                    wanted.add(new Bonus(entry.getKey(), id, modifier.getValue(), modifier.getOperation()));
                }
            }
        }
        List<Bonus> current = applied.get(slot);
        boolean same = current.size() == wanted.size();
        for (int i = 0; same && i < current.size(); i++) same = current.get(i).same(wanted.get(i));
        if (same) return;

        for (Bonus bonus : current) {
            EntityAttributeInstance instance = player.getAttributeInstance(bonus.attribute);
            if (instance != null) instance.removeModifier(bonus.id);
        }
        for (Bonus bonus : wanted) {
            EntityAttributeInstance instance = player.getAttributeInstance(bonus.attribute);
            if (instance == null) continue;
            instance.removeModifier(bonus.id);
            instance.addTemporaryModifier(
                    new EntityAttributeModifier(bonus.id, "fourarms lower hand", bonus.value, bonus.operation));
        }
        current.clear();
        current.addAll(wanted);
    }
}
