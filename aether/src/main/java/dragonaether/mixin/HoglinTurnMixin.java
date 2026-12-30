package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dragonaether.mob.Aurochs;
import dragonaether.mob.Creatures;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What becomes of an aurochs in the warmth. */
@Mixin(Hoglin.class)
public abstract class HoglinTurnMixin {
    @ModifyExpressionValue(method = {"finishConversion", "customServerAiStep"}, at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntityTypes;ZOGLIN:Lnet/minecraft/world/entity/EntityType;"))
    private EntityType<?> dragonAether$dead(EntityType<?> zoglin) {
        return (Object) this instanceof Aurochs ? Creatures.ZOMBIFIED_AUROCHS.get() : zoglin;
    }
}
