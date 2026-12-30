package dragonskills.mixin;

import com.iafenvoy.iceandfire.item.block.entity.DragonForgeBlockEntity;
import dragonskills.Skill;
import dragonskills.effect.SmithSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dragon forges near a smith: they work faster, and sometimes give more. */
@Mixin(value = DragonForgeBlockEntity.class, remap = false)
abstract class DragonForgeMixin {
    @Shadow
    private double cookTime;
    @Shadow
    private NonNullList<ItemStack> forgeItemStacks;

    @Shadow
    public abstract boolean isBurning();

    @Shadow
    public abstract double getMaxCookTime();

    @Inject(method = "tick", at = @At("TAIL"))
    private static void dragonskills$forge(Level level, BlockPos pos, BlockState state, DragonForgeBlockEntity entity, CallbackInfo ci) {
        DragonForgeMixin forge = (DragonForgeMixin) (Object) entity;
        if (level.isClientSide() || !forge.isBurning() || forge.cookTime <= 0) return;
        ServerPlayer smith = SmithSkills.best(level, pos, 16, Skill.DRAGON_BELLOWS);
        if (smith != null) forge.cookTime = Math.min(forge.getMaxCookTime(), forge.cookTime + Skill.DRAGON_BELLOWS.percent(smith));
    }

    @Inject(method = "smeltItem", at = @At(value = "INVOKE", target = "Lcom/iafenvoy/iceandfire/item/block/entity/DragonForgeBlockEntity;setChanged()V"))
    private void dragonskills$forged(CallbackInfo ci) {
        DragonForgeBlockEntity self = (DragonForgeBlockEntity) (Object) this;
        ItemStack output = this.forgeItemStacks.get(2);
        if (self.getLevel() instanceof ServerLevel level && self.getCurrentRecipe().isPresent() && output.getCount() < output.getMaxStackSize()) output.grow(SmithSkills.forged(level, self.getBlockPos()));
    }
}
