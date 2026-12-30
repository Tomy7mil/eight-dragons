package dragonbeasts.mixin;

import dragonbeasts.Voices;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Steps, voices and cries of a creature are as deep as it is old. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyVariable(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float dragonBeasts$depth(float pitch) {
        return (Object) this instanceof Mob mob && !mob.level().isClientSide() ? pitch * Voices.depth(mob) : pitch;
    }
}
