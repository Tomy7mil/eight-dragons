package dragonskills.mixin;

import dragonskills.effect.CookSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Furnaces, smokers and blast furnaces near a cook. */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceMixin {
    @Shadow
    private int litTimeRemaining;
    @Shadow
    private int cookingTimer;
    @Shadow
    private int cookingTotalTime;

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void dragonskills$cook(ServerLevel level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity entity, CallbackInfo ci) {
        FurnaceMixin oven = (FurnaceMixin) (Object) entity;
        if (oven.litTimeRemaining <= 0) return;
        // the last tick is left to the game, which is what makes the result
        if (oven.cookingTimer > 0 && oven.cookingTimer < oven.cookingTotalTime - 1) oven.cookingTimer = Math.min(oven.cookingTotalTime - 1, oven.cookingTimer + CookSkills.cooksFaster(level, pos));
        if (CookSkills.savesFuel(level, pos)) oven.litTimeRemaining++;
    }
}
