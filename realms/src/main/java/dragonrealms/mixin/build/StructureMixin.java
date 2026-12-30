package dragonrealms.mixin.build;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dragonrealms.build.Claims;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Outposts, temples and dungeons keep away from villages and cities. */
@Mixin(Structure.class)
public abstract class StructureMixin {
    @ModifyReturnValue(method = "findValidGenerationPoint", at = @At("RETURN"))
    private Optional<Structure.GenerationStub> dragon_realms$giveWay(Optional<Structure.GenerationStub> found, Structure.GenerationContext context) {
        return found.isPresent() && Claims.taken((Structure) (Object) this, context, found.get().position()) ? Optional.empty() : found;
    }
}
