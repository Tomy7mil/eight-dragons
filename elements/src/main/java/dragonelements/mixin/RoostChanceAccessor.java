package dragonelements.mixin;

import com.iafenvoy.iceandfire.world.structure.DragonRoostStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DragonRoostStructure.class)
public interface RoostChanceAccessor {
    @Invoker("getGenerateChance")
    double dragonElements$chance();
}
