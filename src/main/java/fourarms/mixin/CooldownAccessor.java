package fourarms.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface CooldownAccessor {
    @Accessor("lastAttackedTicks")
    int fourarms$getCooldown();

    @Accessor("lastAttackedTicks")
    void fourarms$setCooldown(int ticks);
}
