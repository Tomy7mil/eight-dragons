package dragonmotion.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface ChargeAccessor {
    @Accessor("attackStrengthTicker")
    void dragonMotion$charge(int ticks);
}
