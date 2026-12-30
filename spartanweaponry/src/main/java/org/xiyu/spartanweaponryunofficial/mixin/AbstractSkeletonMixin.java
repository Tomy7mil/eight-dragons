package org.xiyu.spartanweaponryunofficial.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import net.minecraft.world.entity.Mob;
import org.xiyu.spartanweaponryunofficial.util.MobWeapons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.xiyu.spartanweaponryunofficial.api.tags.ModItemTags;
import org.xiyu.spartanweaponryunofficial.util.Config;

@Mixin(AbstractSkeleton.class)
public class AbstractSkeletonMixin {
    @Shadow
    @Final
    private RangedBowAttackGoal<AbstractSkeleton> bowGoal;

    @Shadow
    @Final
    private MeleeAttackGoal meleeGoal;

    @Inject(at = @At("HEAD"), method = "reassessWeaponGoal()V", cancellable = true)
    private void spartanWeaponry$reassessWeaponGoal(CallbackInfo callback) {
        Level level = ((Mob) (Object) this).level();
        if (level != null && !level.isClientSide()) {
            ItemStack bowStack = ((Mob) (Object) this).getItemInHand(InteractionHand.MAIN_HAND);
            if (bowStack.is(ModItemTags.LONGBOWS)) {
                ((MobAccessor) this).spartanWeaponry$getGoalSelector().removeGoal(this.bowGoal);
                ((MobAccessor) this).spartanWeaponry$getGoalSelector().removeGoal(this.meleeGoal);

                int attackInterval = 20;
                if (level.getDifficulty() != Difficulty.HARD)
                    attackInterval = 40;

                this.bowGoal.setMinAttackInterval(attackInterval);
                ((MobAccessor) this).spartanWeaponry$getGoalSelector().addGoal(4, this.bowGoal);
                callback.cancel();
            }
        }
    }

    // canFireProjectileWeapon(ProjectileWeaponItem) no longer exists; Mob#canUseNonMeleeWeapon(ItemStack) replaced it
    @Inject(at = @At("HEAD"), method = "canUseNonMeleeWeapon(Lnet/minecraft/world/item/ItemStack;)Z", cancellable = true)
    private void spartanWeaponry$canUseNonMeleeWeapon(ItemStack weaponStack, CallbackInfoReturnable<Boolean> callback) {
        if (weaponStack.is(ModItemTags.LONGBOWS))
            callback.setReturnValue(true);
    }

    @Inject(at = @At("TAIL"), method = "populateDefaultEquipmentSlots(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/DifficultyInstance;)V")
    private void spartanWeaponry$populateDefaultEquipmentSlots(RandomSource randomIn, DifficultyInstance difficultyIn, CallbackInfo callback) {
        MobWeapons.tryReplaceMainHand((Mob) (Object) this, ModItemTags.SKELETON_SPAWN_LONGBOWS, difficultyIn,
                Config.INSTANCE.disableSpawningSkeletonWithLongbow.get(),
                Config.INSTANCE.skeletonWithLongbowSpawnChanceNormal.get().floatValue(),
                Config.INSTANCE.skeletonWithLongbowSpawnChanceHard.get().floatValue());
    }
}
