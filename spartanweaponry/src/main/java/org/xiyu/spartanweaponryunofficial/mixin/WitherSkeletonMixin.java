package org.xiyu.spartanweaponryunofficial.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.Mob;
import org.xiyu.spartanweaponryunofficial.util.MobWeapons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.xiyu.spartanweaponryunofficial.api.tags.ModItemTags;
import org.xiyu.spartanweaponryunofficial.util.Config;

@Mixin(WitherSkeleton.class)
public class WitherSkeletonMixin {
    @Inject(at = @At("TAIL"), method = "populateDefaultEquipmentSlots(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/DifficultyInstance;)V")
    private void spartanWeaponry$populateDefaultEquipmentSlots(RandomSource randomIn, DifficultyInstance difficultyIn, CallbackInfo callback) {
        MobWeapons.tryReplaceMainHand((Mob) (Object) this, ModItemTags.WITHER_SKELETON_SPAWN_WEAPONS, difficultyIn,
                !((Mob) (Object) this).getItemBySlot(EquipmentSlot.MAINHAND).is(Items.STONE_SWORD) || Config.INSTANCE.disableSpawningWitherSkeletonWithWeapon.get(),
                Config.INSTANCE.witherSkeletonWithMeleeSpawnChanceNormal.get().floatValue(),
                Config.INSTANCE.witherSkeletonWithMeleeSpawnChanceHard.get().floatValue());
    }
}
