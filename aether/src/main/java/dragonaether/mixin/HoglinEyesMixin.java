package dragonaether.mixin;

import dragonaether.mob.Aurochs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.sensing.HoglinSpecificSensor;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** The sprouts of dusk are to an aurochs what the warped ones are to a hoglin. */
@Mixin(HoglinSpecificSensor.class)
public abstract class HoglinEyesMixin {
    @Inject(method = "findNearestRepellent", at = @At("HEAD"), cancellable = true)
    private void dragonAether$fears(ServerLevel level, Hoglin who, CallbackInfoReturnable<Optional<BlockPos>> back) {
        if (who instanceof Aurochs) back.setReturnValue(level.findBlocksInBoxByManhattanDistance(who.blockPosition(), 8, 4).filterState(s -> s.is(Aurochs.FEARED)).findFirst());
    }
}
