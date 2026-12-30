package org.xiyu.spartanweaponryunofficial.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.Mob;
import org.xiyu.spartanweaponryunofficial.util.MobWeapons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.xiyu.spartanweaponryunofficial.api.tags.ModItemTags;
import org.xiyu.spartanweaponryunofficial.util.Config;

@Mixin(PiglinBrute.class)
public class PiglinBruteMixin {
    @Inject(at = @At("TAIL"), method = "populateDefaultEquipmentSlots(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/DifficultyInstance;)V")
    private void spartanWeaponry$populateDefaultEquipmentSlots(RandomSource randomIn, DifficultyInstance difficultyIn, CallbackInfo callback) {
        MobWeapons.tryReplaceMainHand((Mob) (Object) this, ModItemTags.PIGLIN_BRUTE_SPAWN_WEAPONS, difficultyIn,
                Config.INSTANCE.disableSpawningPiglinWithWeapon.get(),
                Config.INSTANCE.piglinWithMeleeSpawnChanceNormal.get().floatValue(),
                Config.INSTANCE.piglinWithMeleeSpawnChanceHard.get().floatValue());
    }
}
