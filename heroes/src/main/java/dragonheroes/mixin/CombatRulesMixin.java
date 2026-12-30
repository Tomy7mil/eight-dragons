package dragonheroes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dragonheroes.Armour;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CombatRules.class)
abstract class CombatRulesMixin {
    @WrapMethod(method = "getDamageAfterAbsorb")
    private static float dragonheroes$everyPointCounts(LivingEntity victim, float damage, DamageSource source, float armour, float toughness, Operation<Float> original) {
        boolean ours = Armour.counts(victim);
        float left = original.call(victim, damage, source, Math.min(armour, Armour.GAME), ours ? toughness : Math.min(toughness, Armour.GAME_TOUGHNESS));
        return ours ? left * Armour.beyond(victim, source, armour) : left;
    }
}
