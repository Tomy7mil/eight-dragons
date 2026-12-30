package dragonaether.mixin;

import com.mojang.serialization.Lifecycle;
import dragonaether.DragonAether;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A world does not become an experiment because it has the Aether beside it: without this the game frightens people with a warning when they open one from before. */
@Mixin(WorldDimensions.class)
public class WorldDimensionsMixin {
    @Inject(method = "checkStability", at = @At("HEAD"), cancellable = true)
    private static void dragon_aether$known(ResourceKey<LevelStem> key, LevelStem dimension, CallbackInfoReturnable<Lifecycle> info) {
        if (key.identifier().getNamespace().equals(DragonAether.ID)) info.setReturnValue(Lifecycle.stable());
    }
}
