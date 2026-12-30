package dragonelements.mixin;

import com.iafenvoy.iceandfire.world.structure.DragonCaveStructure;
import com.iafenvoy.iceandfire.world.structure.DragonRoostStructure;
import dragonelements.den.Territory;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Fire, ice and lightning keep their distance too. */
@Mixin({DragonCaveStructure.class, DragonRoostStructure.class})
public abstract class TerritoryMixin {
    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void dragonElements$apart(Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (!Territory.free(context, (Structure) (Object) this, (Object) this instanceof DragonCaveStructure)) cir.setReturnValue(Optional.empty());
    }
}
