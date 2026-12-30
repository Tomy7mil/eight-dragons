package dragonaether.mixin;

import dragonaether.boss.Solstice;
import dragonaether.mob.Kin;
import dragonaether.mob.Silver;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.PiglinSpecificSensor;
import net.minecraft.world.level.block.CampfireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** What a cowling is afraid of is a fire that is hot; and the Solstice is to them what the wither is to piglins. */
@Mixin(PiglinSpecificSensor.class)
public abstract class PiglinEyesMixin {
    @Inject(method = "findNearestRepellent", at = @At("HEAD"), cancellable = true)
    private static void dragonAether$fears(ServerLevel level, LivingEntity who, CallbackInfoReturnable<Optional<BlockPos>> back) {
        if (Kin.now()) back.setReturnValue(level.findBlocksInBoxByManhattanDistance(who.blockPosition(), 8, 4).filterState(s -> s.is(Silver.FEARED) && (!s.hasProperty(CampfireBlock.LIT) || s.getValue(CampfireBlock.LIT))).findFirst());
    }

    @Inject(method = "doTick", at = @At("TAIL"))
    private void dragonAether$foe(ServerLevel level, LivingEntity who, CallbackInfo info) {
        if (!Kin.now() || who.getBrain().hasMemoryValue(MemoryModuleType.NEAREST_VISIBLE_NEMESIS)) return;
        who.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES).flatMap(seen -> seen.findClosest(e -> e instanceof Solstice)).ifPresent(e -> who.getBrain().setMemory(MemoryModuleType.NEAREST_VISIBLE_NEMESIS, (Solstice) e));
    }
}
