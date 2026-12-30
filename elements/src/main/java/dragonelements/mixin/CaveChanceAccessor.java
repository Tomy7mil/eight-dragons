package dragonelements.mixin;

import com.iafenvoy.iceandfire.world.structure.DragonCaveStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DragonCaveStructure.class)
public interface CaveChanceAccessor {
    @Invoker("getGenerateChance")
    double dragonElements$chance();
}
