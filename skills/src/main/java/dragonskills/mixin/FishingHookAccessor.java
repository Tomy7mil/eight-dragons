package dragonskills.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FishingHook.class)
public interface FishingHookAccessor {
    @Accessor("timeUntilLured")
    int dragonskills$untilLured();

    @Accessor("timeUntilLured")
    void dragonskills$setUntilLured(int ticks);
}
