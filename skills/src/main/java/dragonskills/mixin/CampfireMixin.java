package dragonskills.mixin;

import dragonskills.effect.CookSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Campfires near a cook. */
@Mixin(CampfireBlockEntity.class)
abstract class CampfireMixin {
    @Shadow
    @Final
    private int[] cookingProgress;
    @Shadow
    @Final
    private int[] cookingTime;

    @Inject(method = "cookTick", at = @At("HEAD"))
    private static void dragonskills$cook(ServerLevel level, BlockPos pos, BlockState state, CampfireBlockEntity entity,
                                          RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> recipes, CallbackInfo ci) {
        CampfireMixin fire = (CampfireMixin) (Object) entity;
        boolean cooking = false;
        for (int slot = 0; slot < fire.cookingProgress.length; slot++) cooking |= !entity.getItems().get(slot).isEmpty();
        int more = cooking ? CookSkills.cooksFaster(level, pos) : 0;
        if (more == 0) return;
        for (int slot = 0; slot < fire.cookingProgress.length; slot++) if (!entity.getItems().get(slot).isEmpty() && fire.cookingProgress[slot] < fire.cookingTime[slot]) fire.cookingProgress[slot] = Math.min(fire.cookingTime[slot], fire.cookingProgress[slot] + more);
    }
}
