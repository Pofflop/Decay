package fourarms.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface UseStateAccessor {
    @Accessor("activeItemStack")
    ItemStack fourarms$getActiveItem();

    @Accessor("activeItemStack")
    void fourarms$setActiveItem(ItemStack stack);

    @Accessor("itemUseTimeLeft")
    int fourarms$getUseLeft();

    @Accessor("itemUseTimeLeft")
    void fourarms$setUseLeft(int ticks);
}
